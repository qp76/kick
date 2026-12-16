package com.kicklite.presentation.profile

import androidx.lifecycle.ViewModel
import com.kicklite.data.local.LevelPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class LevelViewModel @Inject constructor(val levels: LevelPreferences) : ViewModel()
