package com.example.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiVisualRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AiGuideUiState {
    data object Idle : AiGuideUiState
    data object Loading : AiGuideUiState
    data class Streaming(val text: String) : AiGuideUiState
    data class Success(val text: String) : AiGuideUiState
    data class Error(val message: String) : AiGuideUiState
}

sealed interface AiImageEditUiState {
    data object Idle : AiImageEditUiState
    data object Loading : AiImageEditUiState
    data class Success(val bitmap: Bitmap) : AiImageEditUiState
    data class Error(val message: String) : AiImageEditUiState
}

data class PointPin(
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f
)

class AiVisualViewModel(
    private val aiRepository: AiVisualRepository = AiVisualRepository()
) : ViewModel() {

    private val _selectedBitmap = MutableStateFlow<Bitmap?>(null)
    val selectedBitmap: StateFlow<Bitmap?> = _selectedBitmap.asStateFlow()

    private val _pin = MutableStateFlow(PointPin(0.5f, 0.5f))
    val pin: StateFlow<PointPin> = _pin.asStateFlow()

    private val _instruction = MutableStateFlow("")
    val instruction: StateFlow<String> = _instruction.asStateFlow()

    private val _guideState = MutableStateFlow<AiGuideUiState>(AiGuideUiState.Idle)
    val guideState: StateFlow<AiGuideUiState> = _guideState.asStateFlow()

    private val _editState = MutableStateFlow<AiImageEditUiState>(AiImageEditUiState.Idle)
    val editState: StateFlow<AiImageEditUiState> = _editState.asStateFlow()

    fun setBitmap(bitmap: Bitmap) {
        _selectedBitmap.value = bitmap
        _pin.value = PointPin(0.5f, 0.5f)
        _guideState.value = AiGuideUiState.Idle
        _editState.value = AiImageEditUiState.Idle
    }

    fun updatePin(xFraction: Float, yFraction: Float) {
        _pin.value = PointPin(
            xFraction = xFraction.coerceIn(0f, 1f),
            yFraction = yFraction.coerceIn(0f, 1f)
        )
    }

    fun updateInstruction(text: String) {
        _instruction.value = text
    }

    fun askDiagnosisOrAdvice() {
        val bmp = _selectedBitmap.value ?: run {
            _guideState.value = AiGuideUiState.Error("Please select a photo first.")
            return
        }
        val query = _instruction.value.trim().ifBlank {
            "Explain what is at this pointed spot and which local service provider can help."
        }
        val currentPin = _pin.value
        val xPct = (currentPin.xFraction * 100).toInt()
        val yPct = (currentPin.yFraction * 100).toInt()

        viewModelScope.launch {
            _guideState.value = AiGuideUiState.Loading
            try {
                var finalOutput = ""
                aiRepository.streamPointAnalysis(bmp, xPct, yPct, query).collect { accumulated ->
                    finalOutput = accumulated
                    _guideState.value = AiGuideUiState.Streaming(accumulated)
                }
                if (finalOutput.isNotBlank()) {
                    _guideState.value = AiGuideUiState.Success(finalOutput)
                } else {
                    _guideState.value = AiGuideUiState.Error("AI returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                _guideState.value = AiGuideUiState.Error("AI request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _guideState.value = AiGuideUiState.Error(e.localizedMessage ?: "AI analysis failed.")
            }
        }
    }

    fun editPhotoWithNanoBanana() {
        val bmp = _selectedBitmap.value ?: run {
            _editState.value = AiImageEditUiState.Error("Please select a photo first.")
            return
        }
        val query = _instruction.value.trim()
        if (query.isBlank()) {
            _editState.value = AiImageEditUiState.Error("Tell me how to change the pointed part of the picture.")
            return
        }
        val currentPin = _pin.value
        val xPct = (currentPin.xFraction * 100).toInt()
        val yPct = (currentPin.yFraction * 100).toInt()

        viewModelScope.launch {
            _editState.value = AiImageEditUiState.Loading
            aiRepository.editImageAtPoint(bmp, xPct, yPct, query)
                .onSuccess { edited ->
                    _editState.value = AiImageEditUiState.Success(edited)
                }
                .onFailure { err ->
                    _editState.value = AiImageEditUiState.Error(
                        err.localizedMessage ?: "Image editing failed."
                    )
                }
        }
    }

    fun applyEditedImageAsCurrent() {
        val current = _editState.value
        if (current is AiImageEditUiState.Success) {
            _selectedBitmap.value = current.bitmap
            _editState.value = AiImageEditUiState.Idle
        }
    }
}
