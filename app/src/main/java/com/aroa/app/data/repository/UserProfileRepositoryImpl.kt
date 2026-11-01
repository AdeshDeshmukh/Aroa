package com.aroa.app.data.repository

import com.aroa.app.data.local.db.dao.UserProfileDao
import com.aroa.app.data.mapper.toDomain
import com.aroa.app.data.mapper.toEntity
import com.aroa.app.domain.model.UserProfile
import com.aroa.app.domain.repository.UserProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserProfileRepositoryImpl @Inject constructor(
    private val userProfileDao: UserProfileDao
) : UserProfileRepository {

    override fun getUserProfile(): Flow<UserProfile?> {
        return userProfileDao.getUserProfile().map { it?.toDomain() }
    }

    override suspend fun getUserProfileOnce(): UserProfile? {
        return userProfileDao.getUserProfileOnce()?.toDomain()
    }

    override suspend fun saveUserProfile(profile: UserProfile) {
        userProfileDao.insertOrUpdate(profile.toEntity())
    }

    override suspend fun deleteUserProfile() {
        userProfileDao.deleteAll()
    }
}
