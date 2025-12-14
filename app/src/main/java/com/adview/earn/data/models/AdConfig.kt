package com.adview.earn.data.models

data class AdConfig(
    val earningPerAd: Double = 0.25,
    val dailyAdLimit: Int = 10,
    val minWithdrawAmount: Double = 50.0,
    val referralBonus: Double = 10.0,
    val newUserBonus: Double = 5.0
)