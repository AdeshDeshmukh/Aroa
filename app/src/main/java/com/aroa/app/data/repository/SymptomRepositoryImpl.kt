package com.aroa.app.data.repository

import com.aroa.app.data.local.db.dao.SymptomDao
import com.aroa.app.domain.model.SymptomCategory
import com.aroa.app.domain.model.SymptomOption
import com.aroa.app.domain.repository.SymptomRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SymptomRepositoryImpl @Inject constructor(
    private val symptomDao: SymptomDao
) : SymptomRepository {

    override fun getCategoriesWithOptions(): Flow<List<SymptomCategory>> {
        return combine(
            symptomDao.getAllCategories(),
            symptomDao.getAllOptions()
        ) { categories, options ->
            val optionsByCategory = options.groupBy { it.categoryId }
            categories.map { category ->
                SymptomCategory(
                    id = category.id,
                    name = category.name,
                    icon = category.icon,
                    color = category.color,
                    sortOrder = category.sortOrder,
                    options = (optionsByCategory[category.id] ?: emptyList()).map { opt ->
                        SymptomOption(
                            id = opt.id,
                            categoryId = opt.categoryId,
                            name = opt.name,
                            sortOrder = opt.sortOrder
                        )
                    }
                )
            }
        }
    }
}

