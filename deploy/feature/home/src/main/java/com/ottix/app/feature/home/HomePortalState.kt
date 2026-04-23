package com.ottix.app.feature.home

import com.ottix.app.domain.model.HomeBanner
import com.ottix.app.domain.model.HomeFeaturedItem
import com.ottix.app.domain.model.HomePromo
import com.ottix.app.domain.model.Tenant

data class HomeUi(
    val tenant: Tenant,
    /** Banners activos ordenados (hero con desliz si hay más de uno). */
    val banners: List<HomeBanner>,
    val promos: List<HomePromo>,
    /** Destacados ordenados según el backend. */
    val featured: List<HomeFeaturedItem>,
)
