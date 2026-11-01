package com.aroa.app.domain.model

data class SymptomCategory(
    val id: String,
    val name: String,
    val icon: String,
    val color: String,
    val sortOrder: Int,
    val options: List<SymptomOption> = emptyList()
)

data class SymptomOption(
    val id: String,
    val categoryId: String,
    val name: String,
    val sortOrder: Int
)

