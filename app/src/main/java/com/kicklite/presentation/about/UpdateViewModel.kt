package com.kicklite.presentation.about

import androidx.lifecycle.ViewModel
import com.kicklite.data.update.UpdateManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class UpdateViewModel @Inject constructor(val manager: UpdateManager) : ViewModel()
