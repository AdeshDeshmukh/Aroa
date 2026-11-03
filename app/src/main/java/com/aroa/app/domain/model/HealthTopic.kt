package com.aroa.app.domain.model

enum class HealthCategory(val label: String, val colorHex: String) {
    CYCLE_RHYTHM("Cycle Rhythm", "#F59E0B"),
    HORMONES("Hormonal Waves", "#9F7AEA"),
    FERTILITY("Fertility & Ovulation", "#F4A261"),
    SYMPTOMS_WELLNESS("PMS & Symptoms", "#D96B82"),
    CLINICAL_GUIDES("Doctor Communication", "#38A169")
}

data class HealthSection(
    val heading: String,
    val body: String,
    val keyHighlight: String? = null
)

data class HealthTopic(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: HealthCategory,
    val readTimeMinutes: Int,
    val sections: List<HealthSection>,
    val clinicalTakeaway: String,
    val whenToConsultDoctor: String? = null,
    val tags: List<String> = emptyList()
)
