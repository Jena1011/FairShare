package com.fairshare.data

import androidx.compose.runtime.mutableStateOf
import com.fairshare.shared.model.UserDto

object AuthManager {
    var token = mutableStateOf<String?>(null)
    var currentUser = mutableStateOf<UserDto?>(null)

    fun isLoggedIn(): Boolean = token.value != null

    fun login(jwt: String, user: UserDto) {
        token.value = jwt
        currentUser.value = user
    }

    fun logout() {
        token.value = null
        currentUser.value = null
    }
}
