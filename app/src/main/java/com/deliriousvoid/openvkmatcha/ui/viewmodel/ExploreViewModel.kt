package com.deliriousvoid.openvkmatcha.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.deliriousvoid.openvkmatcha.OpenVKMatchaApp
import com.deliriousvoid.openvkmatcha.data.model.UserProfile
import com.deliriousvoid.openvkmatcha.data.repository.ProfileRepository
import com.deliriousvoid.openvkmatcha.util.AppEvents
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

data class FriendBirthday(
    val user: UserProfile,
    val formattedDate: String,
    val daysUntil: Int,
    val ageNext: Int? = null
)

data class ExploreUiState(
    val user: UserProfile? = null,
    val balance: Int = 0,
    val birthdays: List<FriendBirthday> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

class ExploreViewModel(
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExploreUiState(isLoading = true))
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    init {
        loadData()
        viewModelScope.launch {
            AppEvents.refreshProfile.collect {
                loadData()
            }
        }
    }

    fun loadData() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            
            profileRepository.loadExploreData().onSuccess { data ->
                val today = Calendar.getInstance()
                val birthdays = data.friends
                    .mapNotNull { parseFriendBirthday(it, today) }
                    .sortedWith(compareBy({ it.daysUntil }, { it.user.firstName }))

                _uiState.update { it.copy(
                    user = data.user,
                    balance = data.balance,
                    birthdays = birthdays,
                    isLoading = false
                ) }
            }.onFailure { error ->
                _uiState.update { it.copy(
                    isLoading = false,
                    error = error.message
                ) }
            }
        }
    }

    private fun parseFriendBirthday(user: UserProfile, today: Calendar): FriendBirthday? {
        val dateStr = user.bdate ?: return null
        if (dateStr.isBlank()) return null
        val parts = dateStr.split(".").mapNotNull { it.trim().toIntOrNull() }
        if (parts.size < 2) return null
        val day = parts[0]
        val month = parts[1]
        if (day !in 1..31 || month !in 1..12) return null

        val currentYear = today.get(Calendar.YEAR)
        val todayMonth = today.get(Calendar.MONTH) + 1
        val todayDay = today.get(Calendar.DAY_OF_MONTH)

        val nextBdayYear = if (month > todayMonth || (month == todayMonth && day >= todayDay)) {
            currentYear
        } else {
            currentYear + 1
        }

        val nextBdayCal = Calendar.getInstance().apply {
            clear()
            set(nextBdayYear, month - 1, day, 0, 0, 0)
        }

        val todayCal = Calendar.getInstance().apply {
            clear()
            set(currentYear, todayMonth - 1, todayDay, 0, 0, 0)
        }

        val diffMs = nextBdayCal.timeInMillis - todayCal.timeInMillis
        val daysUntil = (diffMs / (24 * 60 * 60 * 1000L)).toInt()

        val ageNext = if (parts.size >= 3) {
            val birthYear = parts[2]
            if (birthYear in 1900..currentYear) {
                nextBdayYear - birthYear
            } else null
        } else null

        val lm = OpenVKMatchaApp.instance.languageManager
        val monthRes = when (month) {
            1 -> com.deliriousvoid.openvkmatcha.R.string.month_1
            2 -> com.deliriousvoid.openvkmatcha.R.string.month_2
            3 -> com.deliriousvoid.openvkmatcha.R.string.month_3
            4 -> com.deliriousvoid.openvkmatcha.R.string.month_4
            5 -> com.deliriousvoid.openvkmatcha.R.string.month_5
            6 -> com.deliriousvoid.openvkmatcha.R.string.month_6
            7 -> com.deliriousvoid.openvkmatcha.R.string.month_7
            8 -> com.deliriousvoid.openvkmatcha.R.string.month_8
            9 -> com.deliriousvoid.openvkmatcha.R.string.month_9
            10 -> com.deliriousvoid.openvkmatcha.R.string.month_10
            11 -> com.deliriousvoid.openvkmatcha.R.string.month_11
            12 -> com.deliriousvoid.openvkmatcha.R.string.month_12
            else -> com.deliriousvoid.openvkmatcha.R.string.month_1
        }
        val monthName = lm.getStringOrDefault(monthRes)

        val formattedDate = when (daysUntil) {
            0 -> lm.getStringOrDefault(com.deliriousvoid.openvkmatcha.R.string.explore_birthday_today)
            1 -> lm.getStringOrDefault(com.deliriousvoid.openvkmatcha.R.string.explore_birthday_tomorrow)
            else -> "$day $monthName"
        }

        return FriendBirthday(
            user = user,
            formattedDate = formattedDate,
            daysUntil = daysUntil,
            ageNext = ageNext
        )
    }

    fun getGreeting(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val resId = when (hour) {
            in 5..11 -> com.deliriousvoid.openvkmatcha.R.string.explore_greeting_morning
            in 12..17 -> com.deliriousvoid.openvkmatcha.R.string.explore_greeting_afternoon
            in 18..23 -> com.deliriousvoid.openvkmatcha.R.string.explore_greeting_evening
            else -> com.deliriousvoid.openvkmatcha.R.string.explore_greeting_night
        }
        return OpenVKMatchaApp.instance.languageManager.getStringOrDefault(resId)
    }

    companion object {
        fun factory(): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val app = OpenVKMatchaApp.instance
                return ExploreViewModel(app.profileRepository) as T
            }
        }
    }
}
