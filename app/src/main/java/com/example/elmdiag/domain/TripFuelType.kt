package com.example.elmdiag.domain

enum class TripFuelType(val title: String, val priceUnit: String) {
    AI_92("АИ-92", "руб/л"),
    AI_95("АИ-95", "руб/л"),
    LPG_PROPANE("LPG пропан", "руб/л"),
    LPG_METHANE("LPG метан", "руб/м³")
}
