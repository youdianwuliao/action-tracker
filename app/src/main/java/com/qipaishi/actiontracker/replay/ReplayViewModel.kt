package com.qipaishi.actiontracker.replay

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.qipaishi.actiontracker.data.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ReplayViewModel(private val dao: SessionDao) : ViewModel() {
    private val _session = MutableStateFlow<SessionWithFrames?>(null)
    val session: StateFlow<SessionWithFrames?> = _session.asStateFlow()

    private val _currentFrame = MutableStateFlow<FrameRecord?>(null)
    val currentFrame: StateFlow<FrameRecord?> = _currentFrame.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _progress = MutableStateFlow(0f)
    val progress: StateFlow<Float> = _progress.asStateFlow()

    private var frames = emptyList<FrameRecord>()
    private var currentIndex = 0
    private var playJob: kotlinx.coroutines.Job? = null

    fun loadSession(id: String) {
        viewModelScope.launch {
            dao.getSessionWithFrames(id)?.let {
                _session.value = it
                frames = it.frames
                if (frames.isNotEmpty()) {
                    currentIndex = 0
                    _currentFrame.value = frames[0]
                }
            }
        }
    }

    fun togglePlay() {
        if (_isPlaying.value) pause() else play()
    }

    private fun play() {
        _isPlaying.value = true
        playJob = viewModelScope.launch {
            while (currentIndex < frames.size - 1 && _isPlaying.value) {
                kotlinx.coroutines.delay(200)  // 回放速度
                currentIndex++
                _currentFrame.value = frames[currentIndex]
                _progress.value = currentIndex.toFloat() / frames.size
            }
            if (currentIndex >= frames.size - 1) {
                _isPlaying.value = false
            }
        }
    }

    private fun pause() {
        _isPlaying.value = false
        playJob?.cancel()
    }

    fun stepForward() {
        if (currentIndex < frames.size - 1) {
            currentIndex++
            _currentFrame.value = frames[currentIndex]
            _progress.value = currentIndex.toFloat() / frames.size
        }
    }

    fun stepBack() {
        if (currentIndex > 0) {
            currentIndex--
            _currentFrame.value = frames[currentIndex]
            _progress.value = currentIndex.toFloat() / frames.size
        }
    }

    fun seekTo(progress: Float) {
        currentIndex = (progress * frames.size).toInt().coerceIn(0, frames.size - 1)
        _currentFrame.value = frames[currentIndex]
        _progress.value = progress
    }

    fun jumpTo(frame: FrameRecord) {
        currentIndex = frames.indexOf(frame).coerceAtLeast(0)
        _currentFrame.value = frame
        _progress.value = currentIndex.toFloat() / frames.size
    }
}