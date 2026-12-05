package com.example.data

data class AccessoryPhotoPreset(
    val label: String,
    val uri: String
)

data class AccessoryStorePreset(
    val name: String,
    val website: String,
    val isOnline: Boolean
)

data class AccessoryProductOption(
    val brand: String,
    val name: String,
    val priceInr: Int,
    val vehicleTypes: Set<VehicleType> = setOf(VehicleType.BIKE, VehicleType.BICYCLE),
    val specsHint: String = ""
)

data class AccessorySubCategorySpec(
    val name: String,
    val vehicleTypes: Set<VehicleType> = setOf(VehicleType.BIKE, VehicleType.BICYCLE),
    val brands: List<String>,
    val productsByBrand: Map<String, List<AccessoryProductOption>>
)

data class AccessoryCategorySpec(
    val category: AccessoryCategory = AccessoryCategory.PROTECTION_ARMOR,
    val bannerTitle: String,
    val bannerSubtitle: String,
    val subCategories: List<AccessorySubCategorySpec>,
    val id: String = category.name,
    val label: String = category.label,
    val iconKey: String = category.name,
    val vehicleTypes: Set<VehicleType> = buildSet {
        if (category.supportsBike) add(VehicleType.BIKE)
        if (category.supportsBicycle) add(VehicleType.BICYCLE)
        if (isEmpty()) {
            add(VehicleType.BIKE)
            add(VehicleType.BICYCLE)
        }
    },
    val photoPresets: List<AccessoryPhotoPreset> = emptyList(),
    val sortOrder: Int = category.ordinal,
    val isActive: Boolean = true
) {
    val isBuiltIn: Boolean
        get() = AccessoryCategory.entries.any { it.name.equals(id, ignoreCase = true) }

    val supportsBike: Boolean
        get() = VehicleType.BIKE in vehicleTypes || subCategories.any { VehicleType.BIKE in it.vehicleTypes }

    val supportsBicycle: Boolean
        get() = VehicleType.BICYCLE in vehicleTypes || subCategories.any { VehicleType.BICYCLE in it.vehicleTypes }
}

data class AccessoryTaxonomyCatalog(
    val id: String = "accessory_taxonomy",
    val title: String = "Mods & Accessories Master Taxonomy",
    val version: Int = AccessoryCatalog.DEFAULT_TAXONOMY_VERSION,
    val catalogRevision: Int = AccessoryCatalog.CATALOG_REVISION,
    val categories: List<AccessoryCategorySpec> = AccessoryCatalog.allDefaultSpecs,
    val storePresets: List<AccessoryStorePreset> = AccessoryCatalog.defaultStorePresets,
    val isSyncedFromCloud: Boolean = false,
    val updatedBy: String = "",
    val updatedAtMs: Long = 0L
) {
    val activeCategories: List<AccessoryCategorySpec>
        get() = categories.filter { it.isActive }.sortedBy { it.sortOrder }.ifEmpty { AccessoryCatalog.allDefaultSpecs }

    val allCategoriesSorted: List<AccessoryCategorySpec>
        get() = categories.sortedBy { it.sortOrder }

    val totalSubCategoriesCount: Int
        get() = categories.sumOf { it.subCategories.size }

    val totalBrandsCount: Int
        get() = categories.sumOf { cat ->
            cat.subCategories.flatMap { sub ->
                (sub.brands + sub.productsByBrand.keys).map { it.trim().lowercase() }
            }.filter { it.isNotEmpty() }.distinct().size
        }

    val totalProductsCount: Int
        get() = categories.sumOf { cat ->
            cat.subCategories.sumOf { sub ->
                sub.productsByBrand.values.sumOf { it.size }
            }
        }

    fun categoriesFor(vehicleType: VehicleType? = null): List<AccessoryCategorySpec> {
        val active = activeCategories
        if (vehicleType == null) return active
        return active.filter { spec ->
            val supportsType = when (vehicleType) {
                VehicleType.BIKE -> spec.supportsBike
                VehicleType.BICYCLE -> spec.supportsBicycle
            }
            supportsType && (spec.subCategories.isEmpty() || spec.subCategories.any { vehicleType in it.vehicleTypes })
        }.ifEmpty { active }
    }

    fun specForId(categoryId: String): AccessoryCategorySpec {
        val normalized = categoryId.trim()
        return categories.firstOrNull { it.id.equals(normalized, ignoreCase = true) }
            ?: categories.firstOrNull { it.label.equals(normalized, ignoreCase = true) }
            ?: runCatching { AccessoryCatalog.specFor(AccessoryCategory.valueOf(normalized.uppercase())) }.getOrNull()
            ?: activeCategories.first()
    }

    fun specFor(category: AccessoryCategory): AccessoryCategorySpec = specForId(category.name)

    fun subCategoriesFor(categoryId: String, vehicleType: VehicleType? = null): List<AccessorySubCategorySpec> {
        val all = specForId(categoryId).subCategories
        if (vehicleType == null) return all
        return all.filter { vehicleType in it.vehicleTypes }.ifEmpty { all }
    }

    fun brandsFor(categoryId: String, subCategoryName: String, vehicleType: VehicleType? = null): List<String> {
        val subs = subCategoriesFor(categoryId, vehicleType)
        val sub = subs.firstOrNull { it.name.equals(subCategoryName.trim(), ignoreCase = true) }
            ?: subs.firstOrNull()
            ?: return emptyList()
        val allBrands = (sub.brands + sub.productsByBrand.keys).distinctBy { it.trim().lowercase() }
        if (vehicleType == null) return allBrands
        val matching = allBrands.filter { brand ->
            val products = sub.productsByBrand.entries
                .firstOrNull { it.key.equals(brand, ignoreCase = true) }
                ?.value.orEmpty()
            products.isEmpty() || products.any { vehicleType in it.vehicleTypes }
        }
        return matching.ifEmpty { allBrands }
    }

    fun productsFor(
        categoryId: String,
        subCategoryName: String,
        brand: String,
        vehicleType: VehicleType? = null
    ): List<AccessoryProductOption> {
        val subs = subCategoriesFor(categoryId, vehicleType)
        val sub = subs.firstOrNull { it.name.equals(subCategoryName.trim(), ignoreCase = true) }
            ?: subs.firstOrNull()
            ?: return emptyList()
        val list = sub.productsByBrand.entries
            .firstOrNull { it.key.equals(brand.trim(), ignoreCase = true) }
            ?.value.orEmpty()
        if (vehicleType == null) return list
        return list.filter { vehicleType in it.vehicleTypes }.ifEmpty { list }
    }

    fun photoPresetsFor(categoryId: String): List<AccessoryPhotoPreset> {
        val spec = specForId(categoryId)
        return spec.photoPresets.ifEmpty {
            runCatching { AccessoryCatalog.photoPresetsFor(spec.category) }.getOrDefault(emptyList())
        }
    }

    fun withCategoryUpserted(spec: AccessoryCategorySpec): AccessoryTaxonomyCatalog {
        val cleanId = AccessoryCatalog.normalizeCategoryId(spec.id.ifBlank { spec.label })
        val cleanLabel = spec.label.trim().ifBlank { cleanId }
        val cleanVehicleTypes = spec.vehicleTypes.ifEmpty { setOf(VehicleType.BIKE, VehicleType.BICYCLE) }
        val normalizedSubs = spec.subCategories.map { sub ->
            val cleanBrands = (sub.brands + sub.productsByBrand.keys)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { it.lowercase() }
            val cleanProducts = LinkedHashMap<String, List<AccessoryProductOption>>()
            sub.productsByBrand.forEach { (b, prods) ->
                val bKey = cleanBrands.firstOrNull { it.equals(b.trim(), ignoreCase = true) } ?: b.trim()
                if (bKey.isNotEmpty()) {
                    cleanProducts[bKey] = prods
                        .map { p ->
                            p.copy(
                                brand = bKey,
                                name = p.name.trim(),
                                priceInr = p.priceInr.coerceAtLeast(0),
                                vehicleTypes = p.vehicleTypes.ifEmpty { sub.vehicleTypes.ifEmpty { cleanVehicleTypes } },
                                specsHint = p.specsHint.trim()
                            )
                        }
                        .filter { it.name.isNotEmpty() }
                        .distinctBy { it.name.lowercase() }
                }
            }
            sub.copy(
                name = sub.name.trim(),
                vehicleTypes = sub.vehicleTypes.ifEmpty { cleanVehicleTypes },
                brands = cleanBrands,
                productsByBrand = cleanProducts
            )
        }.filter { it.name.isNotEmpty() }.distinctBy { it.name.lowercase() }

        val normalizedSpec = spec.copy(
            id = cleanId,
            label = cleanLabel,
            iconKey = spec.iconKey.trim().uppercase().ifBlank { spec.category.name },
            bannerTitle = spec.bannerTitle.trim().ifBlank { "$cleanLabel Upgrades" },
            bannerSubtitle = spec.bannerSubtitle.trim().ifBlank { "Track custom mods, fitment specs, MRP, and purchase store." },
            vehicleTypes = cleanVehicleTypes,
            subCategories = normalizedSubs.ifEmpty {
                listOf(
                    AccessorySubCategorySpec(
                        name = "General $cleanLabel",
                        vehicleTypes = cleanVehicleTypes,
                        brands = emptyList(),
                        productsByBrand = emptyMap()
                    )
                )
            },
            photoPresets = spec.photoPresets
                .filter { it.label.isNotBlank() && it.uri.isNotBlank() }
                .distinctBy { it.uri }
        )

        val exists = categories.any { it.id.equals(cleanId, ignoreCase = true) }
        val nextCategories = if (exists) {
            categories.map { if (it.id.equals(cleanId, ignoreCase = true)) normalizedSpec else it }
        } else {
            categories + normalizedSpec.copy(sortOrder = (categories.maxOfOrNull { it.sortOrder } ?: -1) + 1)
        }
        return copy(categories = nextCategories, version = version + 1)
    }

    fun withCategoryRemoved(categoryId: String): AccessoryTaxonomyCatalog {
        val target = categories.firstOrNull { it.id.equals(categoryId, ignoreCase = true) } ?: return this
        val next = if (target.isBuiltIn) {
            categories.map { if (it.id.equals(categoryId, ignoreCase = true)) it.copy(isActive = false) else it }
        } else {
            categories.filterNot { it.id.equals(categoryId, ignoreCase = true) }
        }
        return copy(categories = next, version = version + 1)
    }

    fun withSubCategoryUpserted(
        categoryId: String,
        subCategoryName: String,
        vehicleTypes: Set<VehicleType> = setOf(VehicleType.BIKE, VehicleType.BICYCLE)
    ): AccessoryTaxonomyCatalog {
        val cleanName = subCategoryName.trim()
        if (cleanName.isEmpty()) return this
        val resolvedTypes = vehicleTypes.ifEmpty { setOf(VehicleType.BIKE, VehicleType.BICYCLE) }
        val next = categories.map { spec ->
            if (!spec.id.equals(categoryId, ignoreCase = true)) return@map spec
            val existing = spec.subCategories.firstOrNull { it.name.equals(cleanName, ignoreCase = true) }
            val updatedSubs = if (existing != null) {
                spec.subCategories.map { sub ->
                    if (sub.name.equals(cleanName, ignoreCase = true)) {
                        sub.copy(name = cleanName, vehicleTypes = resolvedTypes)
                    } else sub
                }
            } else {
                spec.subCategories + AccessorySubCategorySpec(
                    name = cleanName,
                    vehicleTypes = resolvedTypes,
                    brands = emptyList(),
                    productsByBrand = emptyMap()
                )
            }
            spec.copy(
                vehicleTypes = (spec.vehicleTypes + resolvedTypes),
                subCategories = updatedSubs
            )
        }
        return copy(categories = next, version = version + 1)
    }

    fun withSubCategoryRemoved(categoryId: String, subCategoryName: String): AccessoryTaxonomyCatalog {
        val next = categories.map { spec ->
            if (!spec.id.equals(categoryId, ignoreCase = true)) return@map spec
            spec.copy(subCategories = spec.subCategories.filterNot { it.name.equals(subCategoryName.trim(), ignoreCase = true) })
        }
        return copy(categories = next, version = version + 1)
    }

    fun withBrandAdded(categoryId: String, subCategoryName: String, brandName: String): AccessoryTaxonomyCatalog {
        val cleanBrand = brandName.trim()
        val cleanSub = subCategoryName.trim()
        if (cleanBrand.isEmpty() || cleanSub.isEmpty()) return this
        val next = categories.map { spec ->
            if (!spec.id.equals(categoryId, ignoreCase = true)) return@map spec
            val updatedSubs = spec.subCategories.map { sub ->
                if (!sub.name.equals(cleanSub, ignoreCase = true)) return@map sub
                sub.copy(brands = (sub.brands + cleanBrand).distinctBy { it.lowercase() })
            }
            spec.copy(subCategories = updatedSubs)
        }
        return copy(categories = next, version = version + 1)
    }

    fun withBrandRemoved(categoryId: String, subCategoryName: String, brandName: String): AccessoryTaxonomyCatalog {
        val cleanBrand = brandName.trim()
        val cleanSub = subCategoryName.trim()
        val next = categories.map { spec ->
            if (!spec.id.equals(categoryId, ignoreCase = true)) return@map spec
            val updatedSubs = spec.subCategories.map { sub ->
                if (!sub.name.equals(cleanSub, ignoreCase = true)) return@map sub
                sub.copy(
                    brands = sub.brands.filterNot { it.equals(cleanBrand, ignoreCase = true) },
                    productsByBrand = sub.productsByBrand.filterKeys { !it.equals(cleanBrand, ignoreCase = true) }
                )
            }
            spec.copy(subCategories = updatedSubs)
        }
        return copy(categories = next, version = version + 1)
    }

    fun withProductUpserted(
        categoryId: String,
        subCategoryName: String,
        product: AccessoryProductOption
    ): AccessoryTaxonomyCatalog {
        val cleanBrand = product.brand.trim()
        val cleanName = product.name.trim()
        val cleanSub = subCategoryName.trim()
        if (cleanBrand.isEmpty() || cleanName.isEmpty() || cleanSub.isEmpty()) return this
        val next = categories.map { spec ->
            if (!spec.id.equals(categoryId, ignoreCase = true)) return@map spec
            val updatedSubs = spec.subCategories.map { sub ->
                if (!sub.name.equals(cleanSub, ignoreCase = true)) return@map sub
                val brandKey = sub.brands.firstOrNull { it.equals(cleanBrand, ignoreCase = true) } ?: cleanBrand
                val updatedBrands = (sub.brands + brandKey).distinctBy { it.lowercase() }
                val updatedMap = sub.productsByBrand.toMutableMap()
                val existingKey = updatedMap.keys.firstOrNull { it.equals(brandKey, ignoreCase = true) } ?: brandKey
                val cleanProd = product.copy(
                    brand = existingKey,
                    name = cleanName,
                    priceInr = product.priceInr.coerceAtLeast(0),
                    vehicleTypes = product.vehicleTypes.ifEmpty { sub.vehicleTypes },
                    specsHint = product.specsHint.trim()
                )
                val existingList = updatedMap[existingKey].orEmpty()
                val replaced = existingList.filterNot { it.name.equals(cleanName, ignoreCase = true) } + cleanProd
                updatedMap[existingKey] = replaced
                sub.copy(brands = updatedBrands, productsByBrand = updatedMap)
            }
            spec.copy(subCategories = updatedSubs)
        }
        return copy(categories = next, version = version + 1)
    }

    fun withProductRemoved(
        categoryId: String,
        subCategoryName: String,
        brand: String,
        productName: String
    ): AccessoryTaxonomyCatalog {
        val cleanSub = subCategoryName.trim()
        val cleanBrand = brand.trim()
        val cleanProd = productName.trim()
        val next = categories.map { spec ->
            if (!spec.id.equals(categoryId, ignoreCase = true)) return@map spec
            val updatedSubs = spec.subCategories.map { sub ->
                if (!sub.name.equals(cleanSub, ignoreCase = true)) return@map sub
                val existingKey = sub.productsByBrand.keys.firstOrNull { it.equals(cleanBrand, ignoreCase = true) } ?: cleanBrand
                val updatedMap = sub.productsByBrand.toMutableMap()
                val remaining = updatedMap[existingKey].orEmpty().filterNot { it.name.equals(cleanProd, ignoreCase = true) }
                if (remaining.isEmpty()) updatedMap.remove(existingKey) else updatedMap[existingKey] = remaining
                sub.copy(productsByBrand = updatedMap)
            }
            spec.copy(subCategories = updatedSubs)
        }
        return copy(categories = next, version = version + 1)
    }

    fun withPhotoPresetAdded(categoryId: String, label: String, uri: String = ""): AccessoryTaxonomyCatalog {
        val cleanLabel = label.trim()
        if (cleanLabel.isEmpty()) return this
        val next = categories.map { spec ->
            if (!spec.id.equals(categoryId, ignoreCase = true)) return@map spec
            val resolvedUri = uri.trim().ifBlank {
                "rc://acc_${spec.id.lowercase()}_${cleanLabel.lowercase().replace(Regex("[^a-z0-9]+"), "_")}"
            }
            val preset = AccessoryPhotoPreset(label = cleanLabel, uri = resolvedUri)
            spec.copy(photoPresets = (spec.photoPresets + preset).distinctBy { it.uri })
        }
        return copy(categories = next, version = version + 1)
    }

    fun withPhotoPresetRemoved(categoryId: String, uriOrLabel: String): AccessoryTaxonomyCatalog {
        val clean = uriOrLabel.trim()
        val next = categories.map { spec ->
            if (!spec.id.equals(categoryId, ignoreCase = true)) return@map spec
            spec.copy(
                photoPresets = spec.photoPresets.filterNot {
                    it.uri == clean || it.label.equals(clean, ignoreCase = true)
                }
            )
        }
        return copy(categories = next, version = version + 1)
    }

    fun withStorePresetAdded(preset: AccessoryStorePreset): AccessoryTaxonomyCatalog {
        val cleanName = preset.name.trim()
        if (cleanName.isEmpty()) return this
        val clean = preset.copy(name = cleanName, website = preset.website.trim())
        val next = storePresets.filterNot { it.name.equals(cleanName, ignoreCase = true) } + clean
        return copy(storePresets = next, version = version + 1)
    }

    fun withStorePresetRemoved(storeName: String): AccessoryTaxonomyCatalog =
        copy(
            storePresets = storePresets.filterNot { it.name.equals(storeName.trim(), ignoreCase = true) },
            version = version + 1
        )

    /**
     * Merges a newer default Mod & Accessory catalog into an existing cloud taxonomy while
     * preserving all custom Admin additions (categories, subcategories, brands, products, photo
     * presets, and stores) with strict case-insensitive deduplication.
     */
    fun mergeWithDefaults(defaults: AccessoryTaxonomyCatalog): AccessoryTaxonomyCatalog {
        val isRevisionUpgrade = catalogRevision < defaults.catalogRevision
        val byId = LinkedHashMap<String, AccessoryCategorySpec>()
        defaults.allCategoriesSorted.forEach { def -> byId[def.id] = def }

        allCategoriesSorted.forEach { existing ->
            val def = byId[existing.id]
            if (def == null) {
                byId[existing.id] = existing.copy(sortOrder = byId.size)
            } else {
                val mergedSubs = LinkedHashMap<String, AccessorySubCategorySpec>()
                def.subCategories.forEach { s -> mergedSubs[s.name.trim().lowercase()] = s }
                existing.subCategories.forEach { exSub ->
                    val key = exSub.name.trim().lowercase()
                    val defSub = mergedSubs[key]
                    if (defSub == null) {
                        mergedSubs[key] = exSub
                    } else {
                        val mergedBrands = (exSub.brands + defSub.brands)
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinctBy { it.lowercase() }
                        val mergedProdMap = LinkedHashMap<String, List<AccessoryProductOption>>()
                        val allKeys = (defSub.productsByBrand.keys + exSub.productsByBrand.keys)
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                            .distinctBy { it.lowercase() }
                        allKeys.forEach { rawBrand ->
                            val canonicalBrand = mergedBrands.firstOrNull { it.equals(rawBrand, ignoreCase = true) } ?: rawBrand
                            val defProds = defSub.productsByBrand.entries
                                .firstOrNull { it.key.equals(canonicalBrand, ignoreCase = true) }
                                ?.value.orEmpty()
                            val exProds = exSub.productsByBrand.entries
                                .firstOrNull { it.key.equals(canonicalBrand, ignoreCase = true) }
                                ?.value.orEmpty()
                            val prodMap = LinkedHashMap<String, AccessoryProductOption>()
                            if (isRevisionUpgrade) {
                                exProds.forEach { p -> prodMap[p.name.trim().lowercase()] = p.copy(brand = canonicalBrand) }
                                defProds.forEach { p -> prodMap[p.name.trim().lowercase()] = p.copy(brand = canonicalBrand) }
                            } else {
                                defProds.forEach { p -> prodMap[p.name.trim().lowercase()] = p.copy(brand = canonicalBrand) }
                                exProds.forEach { p -> prodMap[p.name.trim().lowercase()] = p.copy(brand = canonicalBrand) }
                            }
                            if (prodMap.isNotEmpty()) {
                                mergedProdMap[canonicalBrand] = prodMap.values.toList()
                            }
                        }
                        mergedSubs[key] = exSub.copy(
                            vehicleTypes = (exSub.vehicleTypes + defSub.vehicleTypes),
                            brands = mergedBrands,
                            productsByBrand = mergedProdMap
                        )
                    }
                }
                byId[existing.id] = existing.copy(
                    vehicleTypes = (existing.vehicleTypes + def.vehicleTypes),
                    subCategories = mergedSubs.values.toList(),
                    photoPresets = (existing.photoPresets + def.photoPresets).distinctBy { it.uri }
                )
            }
        }

        val mergedStores = LinkedHashMap<String, AccessoryStorePreset>()
        storePresets.forEach { s -> mergedStores[s.name.trim().lowercase()] = s }
        defaults.storePresets.forEach { s ->
            val k = s.name.trim().lowercase()
            if (k !in mergedStores) mergedStores[k] = s
        }

        return copy(
            version = maxOf(version, defaults.version) + 1,
            catalogRevision = maxOf(catalogRevision, defaults.catalogRevision),
            categories = byId.values.sortedBy { it.sortOrder },
            storePresets = mergedStores.values.toList()
        )
    }
}

object AccessoryCatalog {

    const val CATALOG_REVISION = 3
    const val DEFAULT_TAXONOMY_VERSION = CATALOG_REVISION

    val availableIconKeys: List<Pair<String, String>> = listOf(
        "PROTECTION_ARMOR" to "Protection",
        "LIGHTING_ELECTRICAL" to "Lighting",
        "EXHAUST_PERFORMANCE" to "Exhaust / Perf",
        "SUSPENSION_CHASSIS" to "Suspension",
        "TYRES_WHEELS" to "Tyres & Wheels",
        "LUGGAGE_RACKS" to "Luggage & Racks",
        "ERGONOMICS_CONTROLS" to "Ergonomics",
        "BRAKING_DRIVETRAIN" to "Braking / Drive",
        "NAVIGATION_MOUNT" to "Navigation / Tech",
        "RECOVERY_OFFROAD" to "Tools & Trail",
        "STYLING_DETAILING" to "Styling & Care",
        "AUDIO" to "Audio / Comms",
        "CUSTOM" to "Custom Mod"
    )

    val defaultStorePresets: List<AccessoryStorePreset> = listOf(
        AccessoryStorePreset("Zana Motorcycles", "https://www.zanamotorcycles.com", isOnline = true),
        AccessoryStorePreset("Maddog India", "https://www.maddog.co.in", isOnline = true),
        AccessoryStorePreset("BigBadBikes", "https://www.bigbadbikes.com", isOnline = true),
        AccessoryStorePreset("Bikenbiker BLR", "https://www.bikenbiker.com", isOnline = false),
        AccessoryStorePreset("Madhus Tyre Hub", "https://www.madhusindia.com", isOnline = false),
        AccessoryStorePreset("BumsOnTheSaddle Cycle Studio", "https://www.bumsonthesaddle.com", isOnline = false),
        AccessoryStorePreset("HighNote Performance", "https://www.highnoteperformance.com", isOnline = true),
        AccessoryStorePreset("Moto Torque", "https://www.mototorque.in", isOnline = true),
        AccessoryStorePreset("Carbon Racing", "https://www.carbonracing.in", isOnline = true),
        AccessoryStorePreset("Auto Engina", "https://www.autoengina.com", isOnline = true),
        AccessoryStorePreset("ViaTerra Gear", "https://www.viaterragear.com", isOnline = true),
        AccessoryStorePreset("Race Dynamics / PowerTRONIC", "https://www.powertronicecu.com", isOnline = true),
        AccessoryStorePreset("LRL Motors", "https://www.lrlmotors.com", isOnline = true),
        AccessoryStorePreset("Amazon India", "https://www.amazon.in", isOnline = true)
    )

    fun normalizeCategoryId(raw: String): String =
        raw.trim()
            .uppercase()
            .replace(Regex("[^A-Z0-9]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "CUSTOM_MOD" }

    private val specsByCategory: Map<AccessoryCategory, AccessoryCategorySpec> = mapOf(
        AccessoryCategory.PROTECTION_ARMOR to AccessoryCategorySpec(
            category = AccessoryCategory.PROTECTION_ARMOR,
            bannerTitle = "Vehicle Protection & Armor",
            bannerSubtitle = "Moto crash guards, bash plates, sliders, bicycle frame guards & trail mudguards.",
            subCategories = listOf(
                AccessorySubCategorySpec(
                    name = "Crash Guards & Engine Bars",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Zana", "Moto Torque", "Auto Engina", "SW-Motech", "Hepco & Becker", "Touratech", "Givi", "Royal Enfield OEM"),
                    productsByBrand = mapOf(
                        "Zana" to listOf(
                            AccessoryProductOption("Zana", "Crash Guard with Delrin Sliders", 4899, setOf(VehicleType.BIKE), "3-point cold-rolled MS guard + replaceable Delrin pucks / highway pegs"),
                            AccessoryProductOption("Zana", "Upper + Lower Adv Engine Guard", 7299, setOf(VehicleType.BIKE), "Dual-tier fairing & engine tubular cage with impact sliders"),
                            AccessoryProductOption("Zana", "Type-2 Heavy-Duty Crash Guard with Sliders", 5099, setOf(VehicleType.BIKE), "Multi-point reinforced frame drop guard (Himalayan 450 / Guerrilla 450 / Classic)")
                        ),
                        "Moto Torque" to listOf(
                            AccessoryProductOption("Moto Torque", "Vortex Crash Guard Pro", 5499, setOf(VehicleType.BIKE), "Laser-cut frame brackets with pucks"),
                            AccessoryProductOption("Moto Torque", "Rhino Adventure Crash Guard", 6499, setOf(VehicleType.BIKE), "Heavy-duty dual-rail touring protection")
                        ),
                        "Auto Engina" to listOf(
                            AccessoryProductOption("Auto Engina", "Heavy-Duty Touring Crash Guard", 5899, setOf(VehicleType.BIKE), "25mm MIG-welded powder-coated steel"),
                            AccessoryProductOption("Auto Engina", "Adventure Pro Engine Guard with Sliders", 7499, setOf(VehicleType.BIKE), "Upper fairing + engine drop protection")
                        ),
                        "SW-Motech" to listOf(
                            AccessoryProductOption("SW-Motech", "Upper Crash Bars", 21500, setOf(VehicleType.BIKE), "27mm weather-resistant steel tubing"),
                            AccessoryProductOption("SW-Motech", "Lower Engine Protection Bars", 19800, setOf(VehicleType.BIKE), "German engineered chassis mount")
                        ),
                        "Hepco & Becker" to listOf(
                            AccessoryProductOption("Hepco & Becker", "Tank & Fairing Guard", 23400, setOf(VehicleType.BIKE), "High-tensile German steel")
                        ),
                        "Touratech" to listOf(
                            AccessoryProductOption("Touratech", "Stainless Steel Crash Bar Set", 28500, setOf(VehicleType.BIKE), "Electropolished 25mm stainless tubing"),
                            AccessoryProductOption("Touratech", "Upper Fairing Crash Bar", 26900, setOf(VehicleType.BIKE), "Expedition radiator & tank shield")
                        ),
                        "Givi" to listOf(
                            AccessoryProductOption("Givi", "TN Series Tubular Engine Guard", 14900, setOf(VehicleType.BIKE), "25mm black steel tube")
                        ),
                        "Royal Enfield OEM" to listOf(
                            AccessoryProductOption("Royal Enfield OEM", "Rally Protection Engine Guard", 4750, setOf(VehicleType.BIKE), "Factory Adventure accessory"),
                            AccessoryProductOption("Royal Enfield OEM", "Compact Engine Guard", 3250, setOf(VehicleType.BIKE), "OEM corrosion-resistant steel guard")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Bash Plates & Sump Guards",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Zana", "Auto Engina", "Moto Torque", "Hepco & Becker", "Touratech", "SW-Motech", "Givi", "Acerbis", "Royal Enfield OEM", "Ducati OEM"),
                    productsByBrand = mapOf(
                        "Zana" to listOf(
                            AccessoryProductOption("Zana", "Aluminium Heavy-Duty Bash Plate", 3799, setOf(VehicleType.BIKE), "4mm 5052 aluminium rock & oil-sump guard with SS hardware"),
                            AccessoryProductOption("Zana", "Mild Steel Heavy-Duty Sump Guard", 2499, setOf(VehicleType.BIKE), "Powder-coated MS underbody engine & exhaust header protection")
                        ),
                        "Auto Engina" to listOf(
                            AccessoryProductOption("Auto Engina", "Aluminium Engine Bash Plate", 3999, setOf(VehicleType.BIKE), "4mm TIG-welded off-road belly shield")
                        ),
                        "Moto Torque" to listOf(
                            AccessoryProductOption("Moto Torque", "Heavy-Duty 4mm Alloy Sump Guard", 4299, setOf(VehicleType.BIKE), "Vented alloy underbelly protection")
                        ),
                        "Hepco & Becker" to listOf(
                            AccessoryProductOption("Hepco & Becker", "Aluminium Engine Skid Plate", 18900, setOf(VehicleType.BIKE), "4mm brushed alloy with oil drain cutout")
                        ),
                        "Touratech" to listOf(
                            AccessoryProductOption("Touratech", "Expedition XL Skid Plate", 27500, setOf(VehicleType.BIKE), "Hydro-formed rally sump protection")
                        ),
                        "SW-Motech" to listOf(
                            AccessoryProductOption("SW-Motech", "Rally Engine Guard", 19500, setOf(VehicleType.BIKE), "Brushed alloy belly pan")
                        ),
                        "Givi" to listOf(
                            AccessoryProductOption("Givi", "RP Series Aluminium Skid Plate", 15800, setOf(VehicleType.BIKE), "Satin anodized 4mm alloy sump shield")
                        ),
                        "Acerbis" to listOf(
                            AccessoryProductOption("Acerbis", "High-Impact Polymer Skid Plate", 9800, setOf(VehicleType.BIKE), "Lightweight quiet rock-deflecting guard")
                        ),
                        "Royal Enfield OEM" to listOf(
                            AccessoryProductOption("Royal Enfield OEM", "Aluminium Sump Guard", 3450, setOf(VehicleType.BIKE), "Factory brushed alloy underbody shield")
                        ),
                        "Ducati OEM" to listOf(
                            AccessoryProductOption("Ducati OEM", "Sumped Aluminium Bash Plate", 16200, setOf(VehicleType.BIKE), "Factory Scrambler off-road guard")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Frame Sliders, Radiator & Engine Covers",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Evotech Performance", "GBRacing", "R&G Racing", "Puig", "SW-Motech", "Zana", "Auto Engina", "Moto Torque", "Carbon Racing", "ViaTerra"),
                    productsByBrand = mapOf(
                        "Evotech Performance" to listOf(
                            AccessoryProductOption("Evotech Performance", "Crash Bobbins & Frame Sliders", 11800, setOf(VehicleType.BIKE), "CNC billet mount + nylon bobbin"),
                            AccessoryProductOption("Evotech Performance", "Hex Radiator Guard", 7400, setOf(VehicleType.BIKE), "Aircraft-grade aluminium stone guard")
                        ),
                        "GBRacing" to listOf(
                            AccessoryProductOption("GBRacing", "FIM Secondary Engine Cover Set", 19600, setOf(VehicleType.BIKE), "60% long glass-fiber nylon composite"),
                            AccessoryProductOption("GBRacing", "Lower Chain Guard (Shark Fin)", 5400, setOf(VehicleType.BIKE), "FIM track-mandated sprocket safety guard")
                        ),
                        "R&G Racing" to listOf(
                            AccessoryProductOption("R&G Racing", "Aero Crash Protectors", 10900, setOf(VehicleType.BIKE), "Teardrop track/street bobbins"),
                            AccessoryProductOption("R&G Racing", "Radiator Guard (Powder-Coated Alloy)", 8900, setOf(VehicleType.BIKE), "Seamless mesh stone & debris shield"),
                            AccessoryProductOption("R&G Racing", "Engine Case Cover Kit", 17500, setOf(VehicleType.BIKE), "4mm polypropylene stator & clutch covers")
                        ),
                        "Puig" to listOf(
                            AccessoryProductOption("Puig", "R19 Frame Sliders", 9500, setOf(VehicleType.BIKE), "No-cut chassis sliders")
                        ),
                        "SW-Motech" to listOf(
                            AccessoryProductOption("SW-Motech", "Frame Slider Kit", 12500, setOf(VehicleType.BIKE), "Abrasion-resistant polyamide pads"),
                            AccessoryProductOption("SW-Motech", "Front & Rear Axle Slider Set", 9400, setOf(VehicleType.BIKE), "Fork & swingarm drop protection")
                        ),
                        "Zana" to listOf(
                            AccessoryProductOption("Zana", "SS Radiator Guard + Oil Cooler Shield", 2299, setOf(VehicleType.BIKE), "Laser-cut honeycomb stainless steel airflow-safe debris shield"),
                            AccessoryProductOption("Zana", "Quick-Release Headlight Grill", 2499, setOf(VehicleType.BIKE), "Powder-coated stainless steel stone & trail lens guard"),
                            AccessoryProductOption("Zana", "Front Fork Sliders", 1049, setOf(VehicleType.BIKE), "CNC Delrin impact pucks + SS axle rod protecting fork lowers & calipers"),
                            AccessoryProductOption("Zana", "Paddock Spool Mounts / Bobbins", 899, setOf(VehicleType.BIKE), "CNC alloy & Delrin swingarm sliders + rear paddock lift spools"),
                            AccessoryProductOption("Zana", "Rear Master Cylinder Protector", 1299, setOf(VehicleType.BIKE), "Laser-cut SS shield protecting rear brake master cylinder"),
                            AccessoryProductOption("Zana", "Fluid Reservoir Cover Guard", 899, setOf(VehicleType.BIKE), "CNC alloy / SS brake fluid cup impact protector"),
                            AccessoryProductOption("Zana", "Chain & Heel Guard Shield", 1599, setOf(VehicleType.BIKE), "Laser-cut powder-coated steel chain line & boot heel guard")
                        ),
                        "Auto Engina" to listOf(
                            AccessoryProductOption("Auto Engina", "SS304 Radiator Guard", 1899, setOf(VehicleType.BIKE), "Rust-proof stainless mesh cooler shield"),
                            AccessoryProductOption("Auto Engina", "Master Cylinder & Brake Fluid Guard", 899, setOf(VehicleType.BIKE), "Laser-cut aluminium reservoir protector")
                        ),
                        "Moto Torque" to listOf(
                            AccessoryProductOption("Moto Torque", "Fork & Swingarm Slider Kit", 2499, setOf(VehicleType.BIKE), "CNC anodized axle bobbins"),
                            AccessoryProductOption("Moto Torque", "CNC Radiator Guard", 2199, setOf(VehicleType.BIKE), "High-airflow perforated alloy mesh")
                        ),
                        "Carbon Racing" to listOf(
                            AccessoryProductOption("Carbon Racing", "Headlight Grill & Master Cylinder Guard", 2250, setOf(VehicleType.BIKE), "Steel mesh lens & reservoir armor")
                        ),
                        "ViaTerra" to listOf(
                            AccessoryProductOption("ViaTerra", "Neoprene Fork Seal Savers", 1199, setOf(VehicleType.BIKE), "Washable mud & grit stanchion sleeves")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Handguards & Lever Guards",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Barkbusters", "SW-Motech", "Touratech", "Acerbis", "Zeta", "Puig", "Auto Engina"),
                    productsByBrand = mapOf(
                        "Barkbusters" to listOf(
                            AccessoryProductOption("Barkbusters", "VPS Two-Point Handguards", 11200, setOf(VehicleType.BIKE), "Heat-treated aluminium backbone"),
                            AccessoryProductOption("Barkbusters", "Storm Weather Handguards", 11800, setOf(VehicleType.BIKE), "Extended cold/rain wind protection"),
                            AccessoryProductOption("Barkbusters", "Jet Tapered Off-Road Handguards", 9800, setOf(VehicleType.BIKE), "Compact enduro/dual-sport wrap-around")
                        ),
                        "SW-Motech" to listOf(
                            AccessoryProductOption("SW-Motech", "Kobra Handguard Kit", 13900, setOf(VehicleType.BIKE), "Closed alloy frame + LED indicator ready"),
                            AccessoryProductOption("SW-Motech", "BBStorm Cold-Weather Handguards", 12800, setOf(VehicleType.BIKE), "Large impact-resistant wind shells")
                        ),
                        "Touratech" to listOf(
                            AccessoryProductOption("Touratech", "Defensa Expedition Handguards", 15900, setOf(VehicleType.BIKE), "Forged aviation-grade alloy frame")
                        ),
                        "Acerbis" to listOf(
                            AccessoryProductOption("Acerbis", "X-Factor Rally Handguards", 8900, setOf(VehicleType.BIKE), "35mm anodized bar + oversized shield")
                        ),
                        "Zeta" to listOf(
                            AccessoryProductOption("Zeta", "Armor Bend Handguard + XC Shield", 7600, setOf(VehicleType.BIKE), "CNC forged alloy clamp")
                        ),
                        "Puig" to listOf(
                            AccessoryProductOption("Puig", "Track Brake Lever Guard", 6800, setOf(VehicleType.BIKE), "CNC machined track-day safety")
                        ),
                        "Auto Engina" to listOf(
                            AccessoryProductOption("Auto Engina", "Reinforced Knuckle & Handguards", 2899, setOf(VehicleType.BIKE), "Aluminium spine + wind deflector shells")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Bicycle Frame Guards & Mudguards",
                    vehicleTypes = setOf(VehicleType.BICYCLE),
                    brands = listOf("RideWrap", "All Mountain Style", "SKS Germany", "Mudhugger", "Zefal"),
                    productsByBrand = mapOf(
                        "RideWrap" to listOf(
                            AccessoryProductOption("RideWrap", "Tailored Frame Protection Kit (Matte)", 8900, setOf(VehicleType.BICYCLE), "95% carbon frame stone-chip & cable rub shield"),
                            AccessoryProductOption("RideWrap", "Covered Fork & Stay Kit", 4400, setOf(VehicleType.BICYCLE), "Self-healing polyurethane film")
                        ),
                        "All Mountain Style" to listOf(
                            AccessoryProductOption("All Mountain Style", "Honeycomb Frame Guard Extra", 3400, setOf(VehicleType.BICYCLE), "380-micron semi-rigid PVC trail armor")
                        ),
                        "SKS Germany" to listOf(
                            AccessoryProductOption("SKS Germany", "Speedrocker Gravel Fender Set", 4800, setOf(VehicleType.BICYCLE), "Quick-release monsoon mudguards up to 42mm"),
                            AccessoryProductOption("SKS Germany", "S-Board + S-Blade Quick-Clip Set", 3600, setOf(VehicleType.BICYCLE), "Tool-free road/hybrid rain fenders")
                        ),
                        "Mudhugger" to listOf(
                            AccessoryProductOption("Mudhugger", "EVO Bolt-On MTB Front Fender", 3600, setOf(VehicleType.BICYCLE), "Recycled PP trail fork mudguard")
                        ),
                        "Zefal" to listOf(
                            AccessoryProductOption("Zefal", "Downtube Armor + Crank Boots", 1650, setOf(VehicleType.BICYCLE), "Carbon crank tip & bottom bracket rock armor")
                        )
                    )
                )
            )
        ),

        AccessoryCategory.LIGHTING_ELECTRICAL to AccessoryCategorySpec(
            category = AccessoryCategory.LIGHTING_ELECTRICAL,
            bannerTitle = "Auxiliary Lighting, Radars & Electrical",
            bannerSubtitle = "Moto fog pods, LED projectors, cycling radar tail lights & high-lumen bar beams.",
            subCategories = listOf(
                AccessorySubCategorySpec(
                    name = "Moto Auxiliary Pods & Fog Lamps",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Maddog", "Denali Electronics", "Baja Designs", "Givi", "HJG"),
                    productsByBrand = mapOf(
                        "Maddog" to listOf(
                            AccessoryProductOption("Maddog", "Delta Aux Lights (3200 Lumens)", 4499, setOf(VehicleType.BIKE), "Compact commuter & highway flood pair"),
                            AccessoryProductOption("Maddog", "Scout Aux Lights (3200 Lumens)", 4999, setOf(VehicleType.BIKE), "IP67 spot-beam touring fog pods"),
                            AccessoryProductOption("Maddog", "ScoutX Aux Lights (4800 Lumens)", 5750, setOf(VehicleType.BIKE), "Compact spot/flood + amber filters"),
                            AccessoryProductOption("Maddog", "Alpha Aux Lights (4800 Lumens)", 7999, setOf(VehicleType.BIKE), "Long-throw highway combo beam"),
                            AccessoryProductOption("Maddog", "Alpha Pro Aux Pods (9600 Lumens)", 11900, setOf(VehicleType.BIKE), "High-output touring & trail pods")
                        ),
                        "Denali Electronics" to listOf(
                            AccessoryProductOption("Denali Electronics", "S4 Flood/Hybrid Aux Pods", 22500, setOf(VehicleType.BIKE), "6,132 lumens compact IP68 touring pods"),
                            AccessoryProductOption("Denali Electronics", "D3 TriOptic LED Light Pods", 34900, setOf(VehicleType.BIKE), "SAE fog/spot modular optics + amber lens"),
                            AccessoryProductOption("Denali Electronics", "D4 2.0 Hybrid Aux Pods", 38000, setOf(VehicleType.BIKE), "Long-range highway combo beam"),
                            AccessoryProductOption("Denali Electronics", "D7 TriOptic LED Light Pods", 54500, setOf(VehicleType.BIKE), "15,330 lumens DataDim capable")
                        ),
                        "Baja Designs" to listOf(
                            AccessoryProductOption("Baja Designs", "S2 Sport Amber Ditch Lights", 24500, setOf(VehicleType.BIKE), "Fog & dust piercing amber beam"),
                            AccessoryProductOption("Baja Designs", "Squadron Pro LED Pair", 44900, setOf(VehicleType.BIKE), "4,600 lumens CopperDrive IP69K"),
                            AccessoryProductOption("Baja Designs", "XL80 High-Output LED Pair", 68500, setOf(VehicleType.BIKE), "9,500 lumens rally-raid beam throw")
                        ),
                        "Givi" to listOf(
                            AccessoryProductOption("Givi", "S322 LED Projector Fog Light Kit", 29500, setOf(VehicleType.BIKE), "Crash-bar mounted Italian projector pods")
                        ),
                        "HJG" to listOf(
                            AccessoryProductOption("HJG", "Mini Drive Dual Color Fog Pods", 2400, setOf(VehicleType.BIKE), "White high / Yellow low beam")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Bicycle Headlights & Rearview Radars",
                    vehicleTypes = setOf(VehicleType.BICYCLE),
                    brands = listOf("Garmin", "Lezyne", "Magicshine", "Cateye", "Bontrager / Trek"),
                    productsByBrand = mapOf(
                        "Garmin" to listOf(
                            AccessoryProductOption("Garmin", "Varia RCT715 Radar + Tail Camera", 39990, setOf(VehicleType.BICYCLE), "140m vehicle alert + 1080p incident recording"),
                            AccessoryProductOption("Garmin", "Varia RTL515 Rearview Radar", 19990, setOf(VehicleType.BICYCLE), "ANT+/BLE peloton mode tail radar")
                        ),
                        "Lezyne" to listOf(
                            AccessoryProductOption("Lezyne", "Macro Drive 1400+ USB-C Light", 8900, setOf(VehicleType.BICYCLE), "Tri-Focus CNC alloy handlebar beam"),
                            AccessoryProductOption("Lezyne", "Strip Drive Pro 400+ Rear Tail Light", 5400, setOf(VehicleType.BICYCLE), "270-degree wide-angle daytime flash")
                        ),
                        "Magicshine" to listOf(
                            AccessoryProductOption("Magicshine", "Allty 1500S Removable-Battery Light", 9200, setOf(VehicleType.BICYCLE), "OLED runtime screen + app tuning"),
                            AccessoryProductOption("Magicshine", "Allty 2000 Dual-Beam OLED Light", 11500, setOf(VehicleType.BICYCLE), "Garmin-quarter mount + wireless remote"),
                            AccessoryProductOption("Magicshine", "SEEMEE 300 Smart Brake Tail Light", 4900, setOf(VehicleType.BICYCLE), "OptiTracing 360-degree brake alert")
                        ),
                        "Cateye" to listOf(
                            AccessoryProductOption("Cateye", "AMPP 1100 + ViZ 300 Combo", 7800, setOf(VehicleType.BICYCLE), "OptiCube lens dawn peloton kit")
                        ),
                        "Bontrager / Trek" to listOf(
                            AccessoryProductOption("Bontrager / Trek", "Ion Pro RT + Flare RT Wireless Combo", 16500, setOf(VehicleType.BICYCLE), "ANT+ auto-on 1300-lumen front + 2km rear")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "LED Headlights, Horns & Harnesses",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Vaishnu", "Denali Electronics", "Maddog", "HEALTECH", "Philips Automotive", "Hella", "Zana"),
                    productsByBrand = mapOf(
                        "Vaishnu" to listOf(
                            AccessoryProductOption("Vaishnu", "Touring 7-inch LED Headlight", 7800, setOf(VehicleType.BIKE), "3-color fog + high beam projector"),
                            AccessoryProductOption("Vaishnu", "Touring 5.75-inch 3-Color LED Headlight", 6800, setOf(VehicleType.BIKE), "Compact plug-n-play touring projector")
                        ),
                        "Denali Electronics" to listOf(
                            AccessoryProductOption("Denali Electronics", "SoundBomb Split Dual-Tone Horn", 6400, setOf(VehicleType.BIKE), "120 dB acoustic compressor horn"),
                            AccessoryProductOption("Denali Electronics", "B6 Auxiliary LED Brake Light", 9900, setOf(VehicleType.BIKE), "Low-profile 6-LED license plate brake pod"),
                            AccessoryProductOption("Denali Electronics", "CANsmart Controller Gen II", 24900, setOf(VehicleType.BIKE), "Plug-n-play CANbus accessory hub")
                        ),
                        "Maddog" to listOf(
                            AccessoryProductOption("Maddog", "Pro Relay Wiring Harness + Switch", 2499, setOf(VehicleType.BIKE), "Waterproof fuse + backlit handlebar switch"),
                            AccessoryProductOption("Maddog", "Pro Switch + Mounting Clamp Kit", 1899, setOf(VehicleType.BIKE), "CNC fork/crash-bar universal mounts")
                        ),
                        "HEALTECH" to listOf(
                            AccessoryProductOption("HEALTECH", "Thunder Box TB-U01 Power Hub", 6900, setOf(VehicleType.BIKE), "Auto-switched smart power distribution")
                        ),
                        "Philips Automotive" to listOf(
                            AccessoryProductOption("Philips Automotive", "Ultinon Pro9100 H4/H7 LED Kit", 6900, setOf(VehicleType.BIKE), "OEM-cutoff crisp white projection")
                        ),
                        "Hella" to listOf(
                            AccessoryProductOption("Hella", "Sharp Tone Dual Supertone Horn Kit", 2450, setOf(VehicleType.BIKE), "115 dB highway-penetrating dual disc horns")
                        ),
                        "Zana" to listOf(
                            AccessoryProductOption("Zana", "Auxiliary / Fog Light Mounting Bracket Kit", 1299, setOf(VehicleType.BIKE), "Bike-specific fork/fairing fog-lamp adapter brackets"),
                            AccessoryProductOption("Zana", "Universal Crash-Guard Aux Light Clamps", 999, setOf(VehicleType.BIKE), "Heavy-duty tubular crash-bar auxiliary lamp clamps (pair)")
                        )
                    )
                )
            )
        ),

        AccessoryCategory.EXHAUST_PERFORMANCE to AccessoryCategorySpec(
            category = AccessoryCategory.EXHAUST_PERFORMANCE,
            bannerTitle = "Exhaust & Performance Upgrades",
            bannerSubtitle = "Titanium slip-ons, high-flow air filters & ECU tuners for motorcycles.",
            subCategories = listOf(
                AccessorySubCategorySpec(
                    name = "Slip-On & Full Exhaust Systems",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Akrapovic", "Termignoni", "SC-Project", "Arrow", "Yoshimura", "AEW", "Red Rooster", "Moto Torque", "Gursewak"),
                    productsByBrand = mapOf(
                        "Akrapovic" to listOf(
                            AccessoryProductOption("Akrapovic", "Titanium Slip-On Line (EC/ECE)", 78000, setOf(VehicleType.BIKE), "Carbon end-cap + weight reduction"),
                            AccessoryProductOption("Akrapovic", "Racing Line Full Titanium System", 132000, setOf(VehicleType.BIKE), "Track header + hex muffler")
                        ),
                        "Termignoni" to listOf(
                            AccessoryProductOption("Termignoni", "Titanium Racing Slip-On", 74000, setOf(VehicleType.BIKE), "Italian titanium sleeve + DB killer")
                        ),
                        "SC-Project" to listOf(
                            AccessoryProductOption("SC-Project", "CRT / S1 Titanium Slip-On", 66000, setOf(VehicleType.BIKE), "MotoGP-derived acoustic note")
                        ),
                        "Arrow" to listOf(
                            AccessoryProductOption("Arrow", "Indy Race Aluminium Dark Slip-On", 49500, setOf(VehicleType.BIKE), "Removable baffle + mid-pipe"),
                            AccessoryProductOption("Arrow", "Pro-Race Nichrom Dark Slip-On", 46000, setOf(VehicleType.BIKE), "Conical MotoGP megaphone profile")
                        ),
                        "Yoshimura" to listOf(
                            AccessoryProductOption("Yoshimura", "AT2 Stainless / Carbon Slip-On", 58000, setOf(VehicleType.BIKE), "Works-finish stainless + matte carbon tip"),
                            AccessoryProductOption("Yoshimura", "R-77 Street Series Slip-On", 64500, setOf(VehicleType.BIKE), "Trapezoidal high-flow superbike can")
                        ),
                        "AEW" to listOf(
                            AccessoryProductOption("AEW", "TE101 Classic Brushed Mufflers", 15500, setOf(VehicleType.BIKE), "Deep bass 650 Twin SS304 pair"),
                            AccessoryProductOption("AEW", "TE102 Conical Touring Slip-Ons", 16200, setOf(VehicleType.BIKE), "Upswept twin stainless mufflers + DB killers"),
                            AccessoryProductOption("AEW", "TE103 Brushed Twin Mufflers", 16900, setOf(VehicleType.BIKE), "650 Twin stainless acoustic upgrade")
                        ),
                        "Red Rooster" to listOf(
                            AccessoryProductOption("Red Rooster", "Rumbler / Polestar SS Slip-On", 11500, setOf(VehicleType.BIKE), "Ceramic wool packed SS304 exhaust"),
                            AccessoryProductOption("Red Rooster", "Stellar Free-Flow Slip-On", 12500, setOf(VehicleType.BIKE), "Brushed stainless touring & street note")
                        ),
                        "Moto Torque" to listOf(
                            AccessoryProductOption("Moto Torque", "Performance Slip-On Exhaust", 9800, setOf(VehicleType.BIKE), "CNC end-cap SS304 free-flow muffler")
                        ),
                        "Gursewak" to listOf(
                            AccessoryProductOption("Gursewak", "SS304 Touring Slip-On", 8500, setOf(VehicleType.BIKE), "Hand-built deep thump exhaust with baffle")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Performance Air Filters & Intakes",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("BMC", "K&N", "DNA Filters", "Ngage Powerparts"),
                    productsByBrand = mapOf(
                        "BMC" to listOf(
                            AccessoryProductOption("BMC", "OEM Replacement Cotton Air Filter", 5400, setOf(VehicleType.BIKE), "Washable high-flow oiled cotton"),
                            AccessoryProductOption("BMC", "Air Filter Cleaning & Oiling Kit", 2400, setOf(VehicleType.BIKE), "Detergent wash + regeneration spray oil")
                        ),
                        "K&N" to listOf(
                            AccessoryProductOption("K&N", "High-Flow Air Filter Element", 6200, setOf(VehicleType.BIKE), "Reusable performance intake element")
                        ),
                        "DNA Filters" to listOf(
                            AccessoryProductOption("DNA Filters", "Stage 2 Airbox Cover + Filter", 9800, setOf(VehicleType.BIKE), "Increased airflow + induction roar")
                        ),
                        "Ngage Powerparts" to listOf(
                            AccessoryProductOption("Ngage Powerparts", "Stage-2 Washable Performance Air Filter", 2999, setOf(VehicleType.BIKE), "Multi-layer oiled cotton OEM-fit intake")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "ECU Piggybacks & Quickshifters",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("PowerTRONIC / FuelX", "HealTech", "Dynojet", "Rapid Bike"),
                    productsByBrand = mapOf(
                        "PowerTRONIC / FuelX" to listOf(
                            AccessoryProductOption("PowerTRONIC / FuelX", "FuelX Lite Plug-n-Play Autotune", 5990, setOf(VehicleType.BIKE), "Auto-adapting closed-loop AFR optimizer"),
                            AccessoryProductOption("PowerTRONIC / FuelX", "FuelX Pro 10-Map Autotune", 8490, setOf(VehicleType.BIKE), "10-map handlebar switch fuel optimizer"),
                            AccessoryProductOption("PowerTRONIC / FuelX", "FuelX Pro+ Autotune Module", 9900, setOf(VehicleType.BIKE), "10-map handlebar AFR optimizer + extra torque"),
                            AccessoryProductOption("PowerTRONIC / FuelX", "PowerTRONIC V4 Piggyback ECU", 24000, setOf(VehicleType.BIKE), "Dual-map ignition & fuel tuner"),
                            AccessoryProductOption("PowerTRONIC / FuelX", "PowerTRONIC Quickshifter Sensor Kit", 11500, setOf(VehicleType.BIKE), "Plug-in clutchless upshift strain gauge")
                        ),
                        "HealTech" to listOf(
                            AccessoryProductOption("HealTech", "iQSE Quickshifter Easy Kit", 26500, setOf(VehicleType.BIKE), "Bluetooth-tuned clutchless upshifts")
                        ),
                        "Dynojet" to listOf(
                            AccessoryProductOption("Dynojet", "Power Commander 6 ECU Tuner", 34000, setOf(VehicleType.BIKE), "Fine-grained dyno fuel mapping")
                        ),
                        "Rapid Bike" to listOf(
                            AccessoryProductOption("Rapid Bike", "EVO Self-Adaptive Fuel Module", 36000, setOf(VehicleType.BIKE), "Full-range auto-remapping injection module")
                        )
                    )
                )
            )
        ),

        AccessoryCategory.SUSPENSION_CHASSIS to AccessoryCategorySpec(
            category = AccessoryCategory.SUSPENSION_CHASSIS,
            bannerTitle = "Suspension & Chassis Tuning",
            bannerSubtitle = "MTB suspension forks & dropper posts, moto monoshocks, fork cartridges & dampers.",
            subCategories = listOf(
                AccessorySubCategorySpec(
                    name = "MTB Suspension Forks & Dropper Posts",
                    vehicleTypes = setOf(VehicleType.BICYCLE),
                    brands = listOf("Fox Racing Shox", "RockShox", "PNW Components", "OneUp Components"),
                    productsByBrand = mapOf(
                        "Fox Racing Shox" to listOf(
                            AccessoryProductOption("Fox Racing Shox", "34 Factory Step-Cast GRIP SL Fork", 84000, setOf(VehicleType.BICYCLE), "Kashima stanchions • 120mm XC/Trail"),
                            AccessoryProductOption("Fox Racing Shox", "36 Factory GRIP X2 Enduro Fork", 104000, setOf(VehicleType.BICYCLE), "Kashima 160mm HSC/LSC all-mountain fork"),
                            AccessoryProductOption("Fox Racing Shox", "Float X Factory Rear Shock", 58000, setOf(VehicleType.BICYCLE), "Piggyback trail air shock with 2-pos lever"),
                            AccessoryProductOption("Fox Racing Shox", "Transfer Factory Dropper Post", 34500, setOf(VehicleType.BICYCLE), "Kashima 150mm internal cable dropper")
                        ),
                        "RockShox" to listOf(
                            AccessoryProductOption("RockShox", "Pike Ultimate Charger 3.1 Fork", 79000, setOf(VehicleType.BICYCLE), "140mm trail air fork + ButterCups"),
                            AccessoryProductOption("RockShox", "Lyrik Ultimate Charger 3.1 Fork", 86000, setOf(VehicleType.BICYCLE), "160mm all-mountain DebonAir+ fork"),
                            AccessoryProductOption("RockShox", "Rudy Ultimate XPLR Gravel Fork", 68000, setOf(VehicleType.BICYCLE), "30mm/40mm 700c gravel suspension"),
                            AccessoryProductOption("RockShox", "Reverb AXS Wireless Dropper Post", 68000, setOf(VehicleType.BICYCLE), "Zero-cable AXS electronic dropper")
                        ),
                        "PNW Components" to listOf(
                            AccessoryProductOption("PNW Components", "Loam Dropper Post + Loam Lever", 21500, setOf(VehicleType.BICYCLE), "Adjustable travel tool-free cartridge")
                        ),
                        "OneUp Components" to listOf(
                            AccessoryProductOption("OneUp Components", "Dropper Post V3 180mm + Remote", 24900, setOf(VehicleType.BICYCLE), "Lightest 180mm trail dropper")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Monoshocks & Fork Cartridge Kits",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Ohlins", "YSS", "WP Pro", "Andreani", "Touratech Suspension", "Hyperpro"),
                    productsByBrand = mapOf(
                        "Ohlins" to listOf(
                            AccessoryProductOption("Ohlins", "STX 46 Adventure Monoshock", 84000, setOf(VehicleType.BIKE), "Remote hydraulic preload + rebound"),
                            AccessoryProductOption("Ohlins", "TTX GP Rear Shock", 138000, setOf(VehicleType.BIKE), "Twin-tube race-spec compression & rebound"),
                            AccessoryProductOption("Ohlins", "NIX 30 Street Fork Cartridge Kit", 96000, setOf(VehicleType.BIKE), "Split compression/rebound front internals")
                        ),
                        "YSS" to listOf(
                            AccessoryProductOption("YSS", "MZ456 Topline Gas Monoshock", 32000, setOf(VehicleType.BIKE), "Adjustable preload & rebound damping"),
                            AccessoryProductOption("YSS", "Fork Upgrade Kit (Springs + PD Valves)", 24500, setOf(VehicleType.BIKE), "Emulators, linear springs & fork top caps")
                        ),
                        "WP Pro" to listOf(
                            AccessoryProductOption("WP Pro", "Apex Pro 6500 Fork Cartridge", 92000, setOf(VehicleType.BIKE), "Closed-cartridge track/ADV front internals")
                        ),
                        "Andreani" to listOf(
                            AccessoryProductOption("Andreani", "Misano Evo Fork Cartridge Kit", 54000, setOf(VehicleType.BIKE), "DLC-coated compression/rebound legs")
                        ),
                        "Touratech Suspension" to listOf(
                            AccessoryProductOption("Touratech Suspension", "Plug & Travel Extreme Monoshock", 115000, setOf(VehicleType.BIKE), "Heavy-luggage expedition PDS shock"),
                            AccessoryProductOption("Touratech Suspension", "Progressive Fork Spring Kit", 16500, setOf(VehicleType.BIKE), "Eliminates brake dive on loaded ADV bikes")
                        ),
                        "Hyperpro" to listOf(
                            AccessoryProductOption("Hyperpro", "Combi Progressive Spring Kit (Front + Rear)", 26500, setOf(VehicleType.BIKE), "Dutch progressive fork & rear spring set")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Steering Dampers & Center Stands",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Scotts Performance", "Ohlins", "Zana", "Auto Engina", "SW-Motech"),
                    productsByBrand = mapOf(
                        "Scotts Performance" to listOf(
                            AccessoryProductOption("Scotts Performance", "Sub-Mount Rotary Steering Damper", 46000, setOf(VehicleType.BIKE), "High-speed rally headshake control")
                        ),
                        "Ohlins" to listOf(
                            AccessoryProductOption("Ohlins", "Linear Track Steering Damper", 34500, setOf(VehicleType.BIKE), "16-click precision damping")
                        ),
                        "Zana" to listOf(
                            AccessoryProductOption("Zana", "Heavy-Duty Center Stand", 3499, setOf(VehicleType.BIKE), "Powder-coated tubular MS upright stand for chain lubing & puncture repair"),
                            AccessoryProductOption("Zana", "CNC Side Stand Extender Shoe", 1349, setOf(VehicleType.BIKE), "Aluminium + SS wide baseplate prevents sinking in mud, sand & tarmac")
                        ),
                        "Auto Engina" to listOf(
                            AccessoryProductOption("Auto Engina", "Heavy-Duty Center Stand + Footpad", 3299, setOf(VehicleType.BIKE), "Powder-coated touring maintenance stand")
                        ),
                        "SW-Motech" to listOf(
                            AccessoryProductOption("SW-Motech", "Sidestand Foot Enlarger + Center Stand", 14500, setOf(VehicleType.BIKE), "Milled alloy mud/sand footpad")
                        )
                    )
                )
            )
        ),

        AccessoryCategory.TYRES_WHEELS to AccessoryCategorySpec(
            category = AccessoryCategory.TYRES_WHEELS,
            bannerTitle = "Tyres, Wheelsets & Tubeless Systems",
            bannerSubtitle = "Road/gravel/MTB tubeless tyres, carbon wheelsets, moto tyres & TPMS.",
            subCategories = listOf(
                AccessorySubCategorySpec(
                    name = "Road, Gravel & MTB Tubeless Tyres",
                    vehicleTypes = setOf(VehicleType.BICYCLE),
                    brands = listOf("Continental", "Maxxis", "Schwalbe", "Pirelli Cycling", "Vittoria"),
                    productsByBrand = mapOf(
                        "Continental" to listOf(
                            AccessoryProductOption("Continental", "Grand Prix 5000 S TR (Pair)", 15800, setOf(VehicleType.BICYCLE), "700x28c BlackChili Vectran tubeless ready"),
                            AccessoryProductOption("Continental", "Terra Trail ShieldWall 700x40c Gravel Pair", 9800, setOf(VehicleType.BICYCLE), "PureGrip gravel compound + sidewall shield")
                        ),
                        "Maxxis" to listOf(
                            AccessoryProductOption("Maxxis", "Rambler EXO/TR 700x45c Gravel Pair", 11200, setOf(VehicleType.BICYCLE), "120 TPI dual-compound fast gravel rubber"),
                            AccessoryProductOption("Maxxis", "Minion DHF + DHR II 29er Trail Pair", 12400, setOf(VehicleType.BICYCLE), "3C MaxxTerra EXO+ mountain grip")
                        ),
                        "Schwalbe" to listOf(
                            AccessoryProductOption("Schwalbe", "Marathon Plus Tour Set", 8400, setOf(VehicleType.BICYCLE), "5mm SmartGuard flat-less touring belt"),
                            AccessoryProductOption("Schwalbe", "G-One Allround TLE 700x40c Gravel Pair", 10800, setOf(VehicleType.BICYCLE), "Addix SpeedGrip fast-rolling gravel tread")
                        ),
                        "Pirelli Cycling" to listOf(
                            AccessoryProductOption("Pirelli Cycling", "Cinturato Gravel M 700x40c Pair", 12600, setOf(VehicleType.BICYCLE), "TechWALL Gravel cut-resistant carcass"),
                            AccessoryProductOption("Pirelli Cycling", "P Zero Race TLR 700x28c Road Pair", 15400, setOf(VehicleType.BICYCLE), "SmartEVO compound WorldTour road rubber")
                        ),
                        "Vittoria" to listOf(
                            AccessoryProductOption("Vittoria", "Corsa Pro Graphene 2.0 TLR Pair", 16900, setOf(VehicleType.BICYCLE), "320 TPI cotton casing pro road tyres"),
                            AccessoryProductOption("Vittoria", "Mezcal XC-Trail 29x2.25 Pair", 11400, setOf(VehicleType.BICYCLE), "4C Graphene low-rolling MTB trail pair")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Carbon Wheelsets, Hubs & Sealant",
                    vehicleTypes = setOf(VehicleType.BICYCLE),
                    brands = listOf("Zipp", "DT Swiss", "Hunt", "Stan's NoTubes", "Muc-Off"),
                    productsByBrand = mapOf(
                        "Zipp" to listOf(
                            AccessoryProductOption("Zipp", "303 Firecrest Carbon Tubeless Wheelset", 168000, setOf(VehicleType.BICYCLE), "25mm internal hookless ZR1 hubs"),
                            AccessoryProductOption("Zipp", "404 Firecrest Carbon Aero Wheelset", 179000, setOf(VehicleType.BICYCLE), "58mm deep ABLC Sawtooth road aero rims")
                        ),
                        "DT Swiss" to listOf(
                            AccessoryProductOption("DT Swiss", "GR 1600 Spline 25 Gravel Wheelset", 58000, setOf(VehicleType.BICYCLE), "DT 350 Ratchet 36T bombproof alloy"),
                            AccessoryProductOption("DT Swiss", "ERC 1400 Dicut 45 Carbon Wheelset", 189000, setOf(VehicleType.BICYCLE), "DT 240 Ratchet EXP endurance aero carbon")
                        ),
                        "Hunt" to listOf(
                            AccessoryProductOption("Hunt", "4 Season All-Road Disc Wheelset", 44000, setOf(VehicleType.BICYCLE), "1620g brass-nipple monsoon commuter")
                        ),
                        "Stan's NoTubes" to listOf(
                            AccessoryProductOption("Stan's NoTubes", "Race Sealant + Brass Tubeless Valves", 3800, setOf(VehicleType.BICYCLE), "XL sealing crystals + 44mm valves")
                        ),
                        "Muc-Off" to listOf(
                            AccessoryProductOption("Muc-Off", "No Puncture Hassle Tubeless Sealant + V2 Valves", 3950, setOf(VehicleType.BICYCLE), "UV-dye latex sealant + CNC 7075 valves")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Moto ADV, Sport & Touring Tyres",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Pirelli", "Michelin", "Metzeler", "Dunlop", "Apollo", "Reise Moto", "CEAT"),
                    productsByBrand = mapOf(
                        "Pirelli" to listOf(
                            AccessoryProductOption("Pirelli", "Diablo Rosso IV Pair", 34500, setOf(VehicleType.BIKE), "Bi-compound hypersport canyon rubber"),
                            AccessoryProductOption("Pirelli", "Angel GT II Sport-Touring Pair", 32500, setOf(VehicleType.BIKE), "High-mileage wet & highway touring radial"),
                            AccessoryProductOption("Pirelli", "Scorpion Rally STR Pair", 31000, setOf(VehicleType.BIKE), "Knobby look with confident lean grip")
                        ),
                        "Michelin" to listOf(
                            AccessoryProductOption("Michelin", "Anakee Adventure 80/20 Pair", 28500, setOf(VehicleType.BIKE), "Dual-compound 2CT+ wet grip ADV tyres"),
                            AccessoryProductOption("Michelin", "Road 6 Touring Pair", 33000, setOf(VehicleType.BIKE), "All-weather high-mileage touring pair"),
                            AccessoryProductOption("Michelin", "Power 6 Hypersport Pair", 35500, setOf(VehicleType.BIKE), "100% silica wet-grip canyon & track pair")
                        ),
                        "Metzeler" to listOf(
                            AccessoryProductOption("Metzeler", "Tourance Next 2 ADV Pair", 31500, setOf(VehicleType.BIKE), "Long-distance highway & gravel stability"),
                            AccessoryProductOption("Metzeler", "Karoo 4 50/50 ADV Pair", 33000, setOf(VehicleType.BIKE), "Scoop-lugged mud & hardpack expedition tyres"),
                            AccessoryProductOption("Metzeler", "Sportec M9 RR Pair", 34500, setOf(VehicleType.BIKE), "Full-silica supersport canyon rubber")
                        ),
                        "Dunlop" to listOf(
                            AccessoryProductOption("Dunlop", "Mutant Crossover Touring Pair", 29500, setOf(VehicleType.BIKE), "M+S all-season supermoto & touring grip"),
                            AccessoryProductOption("Dunlop", "Sportmax Q5A Pair", 32000, setOf(VehicleType.BIKE), "Carbon-reinforced sport-touring compound")
                        ),
                        "Apollo" to listOf(
                            AccessoryProductOption("Apollo", "Alpha H1 Steel Radial Pair", 11200, setOf(VehicleType.BIKE), "Value W-rated sport radial tyres"),
                            AccessoryProductOption("Apollo", "Tramplr XR Dual-Sport Pair", 9600, setOf(VehicleType.BIKE), "70/30 highway & gravel Indian ADV radial")
                        ),
                        "Reise Moto" to listOf(
                            AccessoryProductOption("Reise Moto", "TourR Dual-Sport 50/50 Pair", 9800, setOf(VehicleType.BIKE), "European-engineered Indian ADV & slush tyres"),
                            AccessoryProductOption("Reise Moto", "TrailR 50/50 Adventure Pair", 10400, setOf(VehicleType.BIKE), "Reinforced carcass Himalayan & trail pair"),
                            AccessoryProductOption("Reise Moto", "MotoX Off-Road Knobby Pair", 8900, setOf(VehicleType.BIKE), "Aggressive enduro mud & rally blocks")
                        ),
                        "CEAT" to listOf(
                            AccessoryProductOption("CEAT", "Zoom Rad X1 Radial Pair", 8200, setOf(VehicleType.BIKE), "Budget-friendly street & weekend twisties radial")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Moto Tubeless Conversion & TPMS",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("SensAiry", "Outex", "Way2Speed"),
                    productsByBrand = mapOf(
                        "SensAiry" to listOf(
                            AccessoryProductOption("SensAiry", "Bluetooth Internal TPMS Kit", 5499, setOf(VehicleType.BIKE), "Live phone PSI & tyre temp alerts"),
                            AccessoryProductOption("SensAiry", "External Cap Bluetooth TPMS Kit", 4299, setOf(VehicleType.BIKE), "DIY valve-stem screw-on PSI sensors")
                        ),
                        "Outex" to listOf(
                            AccessoryProductOption("Outex", "Spoke Wheel Tubeless Conversion Kit", 13500, setOf(VehicleType.BIKE), "3-layer heat-resistant rim sealing tape")
                        ),
                        "Way2Speed" to listOf(
                            AccessoryProductOption("Way2Speed", "Spoke Rim Tubeless Sealant Kit", 8500, setOf(VehicleType.BIKE), "Indian ADV spoke-wheel airtight conversion")
                        )
                    )
                )
            )
        ),

        AccessoryCategory.LUGGAGE_RACKS to AccessoryCategorySpec(
            category = AccessoryCategory.LUGGAGE_RACKS,
            bannerTitle = "Luggage Racks, Panniers & Bikepacking",
            bannerSubtitle = "Moto expedition cases & tail racks, plus waterproof bikepacking bags & bicycle carriers.",
            subCategories = listOf(
                AccessorySubCategorySpec(
                    name = "Bikepacking Frame Bags, Panniers & Racks",
                    vehicleTypes = setOf(VehicleType.BICYCLE),
                    brands = listOf("Ortlieb", "Apidura", "Topeak", "Blackburn"),
                    productsByBrand = mapOf(
                        "Ortlieb" to listOf(
                            AccessoryProductOption("Ortlieb", "Back-Roller Classic Panniers (40L Pair)", 18900, setOf(VehicleType.BICYCLE), "IP64 welded waterproof QL2.1 mount"),
                            AccessoryProductOption("Ortlieb", "Seat-Pack 16.5L Waterproof Saddlebag", 16500, setOf(VehicleType.BICYCLE), "Anti-sway roll-top bikepacking tail pack"),
                            AccessoryProductOption("Ortlieb", "Handlebar-Pack 15L Waterproof Roll", 13900, setOf(VehicleType.BICYCLE), "Dual-ended drybag for drop & flat bars")
                        ),
                        "Apidura" to listOf(
                            AccessoryProductOption("Apidura", "Expedition Full Frame Pack 12L", 14200, setOf(VehicleType.BICYCLE), "Hydration port + Hexalon abrasion-proof fabric"),
                            AccessoryProductOption("Apidura", "Racing Saddle Pack 7L", 14800, setOf(VehicleType.BICYCLE), "Ultra-light 210g waterproof brevet pack")
                        ),
                        "Topeak" to listOf(
                            AccessoryProductOption("Topeak", "TetraRack M2L + MTX TrunkBag DXP", 15400, setOf(VehicleType.BICYCLE), "Slide-lock quick-mount commuter & trail rack")
                        ),
                        "Blackburn" to listOf(
                            AccessoryProductOption("Blackburn", "Outpost Elite Handlebar Roll", 11800, setOf(VehicleType.BICYCLE), "Alloy harness + removable dry bag")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Moto Tail Racks & Top Plates",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Viaterra", "Zana", "Auto Engina", "Moto Torque", "SW-Motech", "Hepco & Becker", "Givi"),
                    productsByBrand = mapOf(
                        "Viaterra" to listOf(
                            AccessoryProductOption("Viaterra", "Modular Tail Rack + Mounting Plate", 4999, setOf(VehicleType.BIKE), "CNC alloy plate with strap slots"),
                            AccessoryProductOption("Viaterra", "Quick-Release Tank Ring Adapter", 2499, setOf(VehicleType.BIKE), "Bolt-on fuel cap magnetic/lock adapter"),
                            AccessoryProductOption("Viaterra", "Silicone Exhaust Heat Shield", 1299, setOf(VehicleType.BIKE), "Protects soft saddlebags from hot mufflers")
                        ),
                        "Zana" to listOf(
                            AccessoryProductOption("Zana", "Top Rack with Reinforced Bracing", 2899, setOf(VehicleType.BIKE), "Bolt-on tubular MS/aluminium plate rack pre-drilled for top boxes"),
                            AccessoryProductOption("Zana", "Top Rack + Removable Backrest Combo", 4299, setOf(VehicleType.BIKE), "Integrated height-adjustable waterproof pillion backrest + luggage plate"),
                            AccessoryProductOption("Zana", "22L Compact Aluminium Top Box + Base Plate", 9500, setOf(VehicleType.BIKE), "Full aluminium city top case, SS copy-proof lock & washable waterproof liner"),
                            AccessoryProductOption("Zana", "35L Aluminium Top Box + Base Plate", 10999, setOf(VehicleType.BIKE), "Full aluminium solo touring case, corner armors, SS lock & waterproof liner"),
                            AccessoryProductOption("Zana", "45L Aluminium Top Box + Base Plate", 12999, setOf(VehicleType.BIKE), "Full aluminium 1-helmet touring top case, corner armors & backrest cushion ready"),
                            AccessoryProductOption("Zana", "55L Aluminium Top Box + Base Plate", 15499, setOf(VehicleType.BIKE), "Expedition-capacity full aluminium top case with tie-down loops & SS locks"),
                            AccessoryProductOption("Zana", "32L ABS Plastic Top Box + Base Plate", 3799, setOf(VehicleType.BIKE), "Lightweight impact-resistant ABS commute top box with weatherproof seal"),
                            AccessoryProductOption("Zana", "45L ABS / Nomada Top Box + Backrest", 7299, setOf(VehicleType.BIKE), "Reinforced ABS touring top box with universal plate & pillion backrest pad"),
                            AccessoryProductOption("Zana", "55L ABS Plastic Top Box + Base Plate", 9499, setOf(VehicleType.BIKE), "Large-volume lightweight ABS touring top case with quick-release base plate")
                        ),
                        "Auto Engina" to listOf(
                            AccessoryProductOption("Auto Engina", "Heavy-Duty Top Rack + Mounting Plate", 3699, setOf(VehicleType.BIKE), "CNC steel carrier rated for 12kg touring load")
                        ),
                        "Moto Torque" to listOf(
                            AccessoryProductOption("Moto Torque", "Rear Luggage Carrier & Tail Plate", 3499, setOf(VehicleType.BIKE), "Tie-down slotted powder-coated tail rack")
                        ),
                        "SW-Motech" to listOf(
                            AccessoryProductOption("SW-Motech", "ADVENTURE-RACK Carrier", 14900, setOf(VehicleType.BIKE), "4mm forged aluminium extreme duty")
                        ),
                        "Hepco & Becker" to listOf(
                            AccessoryProductOption("Hepco & Becker", "Alurack Top Case Carrier", 17900, setOf(VehicleType.BIKE), "German die-cast aluminium top box mount")
                        ),
                        "Givi" to listOf(
                            AccessoryProductOption("Givi", "Monokey Top Box Rack + M8A Plate", 16500, setOf(VehicleType.BIKE), "Quick-latch top case mount")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Moto Pannier Racks & Hard Cases",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Touratech", "SW-Motech", "Hepco & Becker", "Givi", "Triumph OEM", "Zana", "Auto Engina", "Moto Torque", "Lone Rider"),
                    productsByBrand = mapOf(
                        "Touratech" to listOf(
                            AccessoryProductOption("Touratech", "Zega Evo Aluminium Pannier System", 118000, setOf(VehicleType.BIKE), "38L + 45L expedition hard cases + rack"),
                            AccessoryProductOption("Touratech", "Zega Pro 38L Top Case + Rapid-Trap", 48000, setOf(VehicleType.BIKE), "Tool-free quick-release anodized alloy box")
                        ),
                        "SW-Motech" to listOf(
                            AccessoryProductOption("SW-Motech", "TRAX ADV Aluminium Pannier System (37L/45L)", 112000, setOf(VehicleType.BIKE), "Robot-welded waterproof alloy cases + PRO racks"),
                            AccessoryProductOption("SW-Motech", "PRO Side Carrier Quick-Lock", 27500, setOf(VehicleType.BIKE), "2.5mm removable steel pannier side frames")
                        ),
                        "Hepco & Becker" to listOf(
                            AccessoryProductOption("Hepco & Becker", "Xplorer 30L/40L Aluminium Case Set", 98000, setOf(VehicleType.BIKE), "Anodized alloy + impact-molded polymer corners"),
                            AccessoryProductOption("Hepco & Becker", "C-Bow Soft Luggage Side Carrier", 21500, setOf(VehicleType.BIKE), "Key-locked discreet side bag mounting bows")
                        ),
                        "Givi" to listOf(
                            AccessoryProductOption("Givi", "Trekker Outback 37L/48L Pair", 78000, setOf(VehicleType.BIKE), "Die-cast corner reinforced alloy boxes"),
                            AccessoryProductOption("Givi", "Alaska 36L Aluminium Side Case Pair", 72000, setOf(VehicleType.BIKE), "Monokey WIRELEASE quick-detach alloy cases"),
                            AccessoryProductOption("Givi", "Trekker Outback 58L Top Case", 44500, setOf(VehicleType.BIKE), "Fits two modular helmets inside")
                        ),
                        "Triumph OEM" to listOf(
                            AccessoryProductOption("Triumph OEM", "Expedition Aluminium Panniers (Pair)", 96000, setOf(VehicleType.BIKE), "37L Givi-engineered key-matched boxes")
                        ),
                        "Zana" to listOf(
                            AccessoryProductOption("Zana", "Saddle Stay (Standard with Exhaust Shield)", 2899, setOf(VehicleType.BIKE), "Powder-coated MS cross-braced soft luggage side rails with muffler guard"),
                            AccessoryProductOption("Zana", "Saddle Stay + Jerrycan Mount", 3999, setOf(VehicleType.BIKE), "Anti-sway touring side frames with integrated 5L jerry can mounting provision"),
                            AccessoryProductOption("Zana", "36L Aluminium Panniers (Side Box Pair + Frame)", 32999, setOf(VehicleType.BIKE), "Waterproof full-aluminium side adventure boxes with bike-specific anti-wobble frame")
                        ),
                        "Auto Engina" to listOf(
                            AccessoryProductOption("Auto Engina", "Saddle Stay + Jerrycan Support", 3999, setOf(VehicleType.BIKE), "Cross-braced tubular soft pannier guard")
                        ),
                        "Moto Torque" to listOf(
                            AccessoryProductOption("Moto Torque", "Touring Saddle Stay Frame", 3799, setOf(VehicleType.BIKE), "Bolt-on exhaust-safe luggage side rails")
                        ),
                        "Lone Rider" to listOf(
                            AccessoryProductOption("Lone Rider", "MotoBags Semi-Rigid 31L/38L", 89000, setOf(VehicleType.BIKE), "Hypalon waterproof quick-release panniers")
                        )
                    )
                )
            )
        ),

        AccessoryCategory.ERGONOMICS_CONTROLS to AccessoryCategorySpec(
            category = AccessoryCategory.ERGONOMICS_CONTROLS,
            bannerTitle = "Ergonomics, Cockpit & Contact Points",
            bannerSubtitle = "Moto risers, rearsets & seats plus cycling saddles, drop bars, grips & clipless pedals.",
            subCategories = listOf(
                AccessorySubCategorySpec(
                    name = "Bicycle Saddles, Drop Bars & Pedals",
                    vehicleTypes = setOf(VehicleType.BICYCLE),
                    brands = listOf("Brooks England", "Fizik", "Ergon", "Shimano", "Crankbrothers", "Zipp"),
                    productsByBrand = mapOf(
                        "Brooks England" to listOf(
                            AccessoryProductOption("Brooks England", "B17 Carved / Cambium C17 Saddle", 14500, setOf(VehicleType.BICYCLE), "All-weather vulcanized rubber or vegetable-tanned leather")
                        ),
                        "Fizik" to listOf(
                            AccessoryProductOption("Fizik", "Tempo Argo R3 Carbon Rail Saddle", 16200, setOf(VehicleType.BICYCLE), "Short-nosed endurance pelvic support"),
                            AccessoryProductOption("Fizik", "Vento Antares R1 Carbon Saddle", 19500, setOf(VehicleType.BICYCLE), "Low-profile racing saddle with carbon shell")
                        ),
                        "Ergon" to listOf(
                            AccessoryProductOption("Ergon", "GP1 BioKork / SM Pro Trail Saddle", 8900, setOf(VehicleType.BICYCLE), "Orthopedic wrist & sit-bone relief")
                        ),
                        "Shimano" to listOf(
                            AccessoryProductOption("Shimano", "PD-M520 / PD-EH500 Dual-Sided SPD Pedals", 6800, setOf(VehicleType.BICYCLE), "Flat commute side + SPD clipless release"),
                            AccessoryProductOption("Shimano", "PD-R7000 105 Carbon SPD-SL Pedals", 10900, setOf(VehicleType.BICYCLE), "Wide carbon body road clipless pedals")
                        ),
                        "Crankbrothers" to listOf(
                            AccessoryProductOption("Crankbrothers", "Stamp 7 Alloy MTB Flat Pedals", 13900, setOf(VehicleType.BICYCLE), "Concave 11mm forged platform + 10 pins"),
                            AccessoryProductOption("Crankbrothers", "Eggbeater 3 Clipless MTB/Gravel Pedals", 11800, setOf(VehicleType.BICYCLE), "4-sided mud-shedding stainless entry")
                        ),
                        "Zipp" to listOf(
                            AccessoryProductOption("Zipp", "Service Course SL-70 XPLR Gravel Drop Bar", 11200, setOf(VehicleType.BICYCLE), "11-degree flared 7050 alloy adventure bar")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Moto Handlebar Risers & Grips",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Rox Speed FX", "SW-Motech", "Domino", "ProTaper", "Oxford", "Carbon Racing", "Auto Engina", "Zana"),
                    productsByBrand = mapOf(
                        "Rox Speed FX" to listOf(
                            AccessoryProductOption("Rox Speed FX", "2-Inch Pivoting Handlebar Risers", 8900, setOf(VehicleType.BIKE), "Forward/back sweep angle adjust")
                        ),
                        "SW-Motech" to listOf(
                            AccessoryProductOption("SW-Motech", "Barback Risers (30mm Up / 22mm Back)", 9800, setOf(VehicleType.BIKE), "CNC anodized German ergonomic risers"),
                            AccessoryProductOption("SW-Motech", "ION / EVO Adjustable Footrest Kit", 14500, setOf(VehicleType.BIKE), "36-position stainless adventure pegs")
                        ),
                        "Domino" to listOf(
                            AccessoryProductOption("Domino", "XM2 Superbike Race Grips", 1950, setOf(VehicleType.BIKE), "Dual-compound soft palm tack")
                        ),
                        "ProTaper" to listOf(
                            AccessoryProductOption("ProTaper", "Contour Raptor Fatbar 1-1/8\"", 8400, setOf(VehicleType.BIKE), "7050 alloy off-road handlebar"),
                            AccessoryProductOption("ProTaper", "EVO Adventure High Handlebar 1-1/8\"", 11500, setOf(VehicleType.BIKE), "Flex-tuned magnesium alloy touring bar")
                        ),
                        "Oxford" to listOf(
                            AccessoryProductOption("Oxford", "HotGrips Pro Heated Grips", 11900, setOf(VehicleType.BIKE), "Integrated 3-stage smart thermostatic grips")
                        ),
                        "Carbon Racing" to listOf(
                            AccessoryProductOption("Carbon Racing", "Pull-Back CNC Handlebar Risers", 2850, setOf(VehicleType.BIKE), "Upright long-distance posture")
                        ),
                        "Auto Engina" to listOf(
                            AccessoryProductOption("Auto Engina", "CNC Straight & Pullback Handlebar Risers", 2499, setOf(VehicleType.BIKE), "6061-T6 billet touring riser blocks")
                        ),
                        "Zana" to listOf(
                            AccessoryProductOption("Zana", "CNC Handlebar Risers + GPS Bar", 2799, setOf(VehicleType.BIKE), "CNC billet 25-30mm lift / offset risers for upright touring & standing control"),
                            AccessoryProductOption("Zana", "Pivoting CNC Handlebar Risers", 11499, setOf(VehicleType.BIKE), "Multi-angle articulating billet risers for custom touring reach & height")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Rearsets, Levers & Bar-End Mirrors",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("KTM Powerparts", "Rizoma", "Puig", "ASV", "Evotech Performance", "Touratech", "Royal Enfield OEM", "Zana"),
                    productsByBrand = mapOf(
                        "KTM Powerparts" to listOf(
                            AccessoryProductOption("KTM Powerparts", "Factory CNC Rearsets", 29500, setOf(VehicleType.BIKE), "Multi-position GP/Street track pegs")
                        ),
                        "Rizoma" to listOf(
                            AccessoryProductOption("Rizoma", "Spy-R / Reverse Retro Bar-End Mirrors", 18500, setOf(VehicleType.BIKE), "Anti-glare convex CNC billet mirror"),
                            AccessoryProductOption("Rizoma", "Stealth Aero Winglet Mirrors", 46000, setOf(VehicleType.BIKE), "Rotating downforce billet superbike mirrors"),
                            AccessoryProductOption("Rizoma", "Next CNC Brake Fluid Reservoir", 9200, setOf(VehicleType.BIKE), "Billet alloy cockpit fluid cup + level window")
                        ),
                        "Puig" to listOf(
                            AccessoryProductOption("Puig", "3.0 Folding Brake & Clutch Levers", 11400, setOf(VehicleType.BIKE), "6-click reach + crash-fold hinge")
                        ),
                        "ASV" to listOf(
                            AccessoryProductOption("ASV", "F3 Unbreakable Shorty Lever Pair", 14200, setOf(VehicleType.BIKE), "90-degree pivot unbreakable design")
                        ),
                        "Evotech Performance" to listOf(
                            AccessoryProductOption("Evotech Performance", "EVO Folding Clutch & Brake Lever Set", 16500, setOf(VehicleType.BIKE), "CNC billet pivot levers with 6-pos adjuster")
                        ),
                        "Touratech" to listOf(
                            AccessoryProductOption("Touratech", "Works Rally Stainless Footpegs", 13900, setOf(VehicleType.BIKE), "52mm wide claw-tooth standing pegs"),
                            AccessoryProductOption("Touratech", "Adventure Folding Mirrors", 7400, setOf(VehicleType.BIKE), "Off-road fold-in vibration-resistant pair")
                        ),
                        "Royal Enfield OEM" to listOf(
                            AccessoryProductOption("Royal Enfield OEM", "Touring Bar-End Mirrors", 6450, setOf(VehicleType.BIKE), "Forged black billet OEM wide-view mirrors")
                        ),
                        "Zana" to listOf(
                            AccessoryProductOption("Zana", "Ergonomic Wide Footpegs / Rear Footrest (Pair)", 1799, setOf(VehicleType.BIKE), "Wide grip-tooth touring footpeg pair reducing vibration & boosting standing grip"),
                            AccessoryProductOption("Zana", "CNC Mirror Extenders (Pair)", 1199, setOf(VehicleType.BIKE), "Billet alloy mirror spacers widening rear visibility in riding jackets")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Touring Windscreens & Comfort Seats",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Givi", "Puig", "Touratech", "Sahara Seats", "Grand Pitstop", "TechSpec", "Carbon Racing", "Zana", "Auto Engina"),
                    productsByBrand = mapOf(
                        "Givi" to listOf(
                            AccessoryProductOption("Givi", "Tall Touring Airflow Windscreen", 12900, setOf(VehicleType.BIKE), "+14cm height, zero helmet buffeting")
                        ),
                        "Puig" to listOf(
                            AccessoryProductOption("Puig", "R-Racer Track Bubble Visor", 9200, setOf(VehicleType.BIKE), "Double-height tuck aerodynamics"),
                            AccessoryProductOption("Puig", "Clip-On Multi-Adjustable Visor Deflector", 7800, setOf(VehicleType.BIKE), "No-drill highway wind-noise spoiler")
                        ),
                        "Touratech" to listOf(
                            AccessoryProductOption("Touratech", "DriRide Breathable Comfort Seat", 42000, setOf(VehicleType.BIKE), "Anatomical all-day ADV saddle")
                        ),
                        "Sahara Seats" to listOf(
                            AccessoryProductOption("Sahara Seats", "Dual-Density Gel Touring Seat", 5800, setOf(VehicleType.BIKE), "Breathable diamond-stitch long haul")
                        ),
                        "Grand Pitstop" to listOf(
                            AccessoryProductOption("Grand Pitstop", "Air Comfy Cruiser Gel Seat Cushion", 2499, setOf(VehicleType.BIKE), "Air-cell pressure relief touring pad")
                        ),
                        "TechSpec" to listOf(
                            AccessoryProductOption("TechSpec", "SnakeSkin Tank Grip Kit", 4950, setOf(VehicleType.BIKE), "0.125\" high-traction knee lock pads")
                        ),
                        "Carbon Racing" to listOf(
                            AccessoryProductOption("Carbon Racing", "Wanderer Tall Visor + GPS Bar", 3600, setOf(VehicleType.BIKE), "Integrated 22mm accessory crossbar"),
                            AccessoryProductOption("Carbon Racing", "Footpeg Lowering & Touring Kit", 2950, setOf(VehicleType.BIKE), "Relaxed knee angle for tall riders")
                        ),
                        "Zana" to listOf(
                            AccessoryProductOption("Zana", "Tall Touring Windscreen + Brace", 3899, setOf(VehicleType.BIKE), "High-impact polycarbonate tall visor with anti-vibration brace"),
                            AccessoryProductOption("Zana", "Pillion Backrest with Cushion", 1699, setOf(VehicleType.BIKE), "Powder-coated steel backrest with 100% waterproof comfort cushion")
                        ),
                        "Auto Engina" to listOf(
                            AccessoryProductOption("Auto Engina", "Windscreen Extender Clip-On", 1899, setOf(VehicleType.BIKE), "Adjustable height touring wind deflector")
                        )
                    )
                )
            )
        ),

        AccessoryCategory.BRAKING_DRIVETRAIN to AccessoryCategorySpec(
            category = AccessoryCategory.BRAKING_DRIVETRAIN,
            bannerTitle = "Braking & Drivetrain",
            bannerSubtitle = "Brembo calipers, sintered pads & X-ring chains plus Shimano/SRAM groupsets, hydraulic brakes & waxed chains.",
            subCategories = listOf(
                AccessorySubCategorySpec(
                    name = "Bicycle Groupsets, Waxed Chains & Cassettes",
                    vehicleTypes = setOf(VehicleType.BICYCLE),
                    brands = listOf("Shimano", "SRAM", "KMC", "Silca"),
                    productsByBrand = mapOf(
                        "Shimano" to listOf(
                            AccessoryProductOption("Shimano", "105 Di2 R7170 12-Speed Groupset", 118000, setOf(VehicleType.BICYCLE), "Wireless cockpit hydraulic disc shifting"),
                            AccessoryProductOption("Shimano", "Ultegra Di2 R8170 12-Speed Groupset", 178000, setOf(VehicleType.BICYCLE), "Hyperglide+ semi-wireless race drivetrain"),
                            AccessoryProductOption("Shimano", "GRX RX820 1x12 Gravel Upgrade Kit", 74000, setOf(VehicleType.BICYCLE), "Shadow RD+ clutch + 10-45T cassette")
                        ),
                        "SRAM" to listOf(
                            AccessoryProductOption("SRAM", "GX Eagle T-Type AXS Transmission", 98000, setOf(VehicleType.BICYCLE), "Hangerless direct-mount MTB drivetrain"),
                            AccessoryProductOption("SRAM", "X0 Eagle T-Type AXS Transmission", 142000, setOf(VehicleType.BICYCLE), "Enduro-rated forged alloy wireless transmission"),
                            AccessoryProductOption("SRAM", "Rival eTap AXS 2x12 Wireless Groupset", 112000, setOf(VehicleType.BICYCLE), "Full wireless road/all-road electronic shifting")
                        ),
                        "KMC" to listOf(
                            AccessoryProductOption("KMC", "X12 Ti-N Gold 12-Speed Chain", 5200, setOf(VehicleType.BICYCLE), "Titanium nitride low-friction MTB/road chain")
                        ),
                        "Silca" to listOf(
                            AccessoryProductOption("Silca", "Secret Chain Blend Hot Melt Wax Kit", 4600, setOf(VehicleType.BICYCLE), "Tungsten disulfide whisper-quiet wax")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Bicycle Hydraulic Disc Brakes & Rotors",
                    vehicleTypes = setOf(VehicleType.BICYCLE),
                    brands = listOf("Shimano", "SRAM", "Magura"),
                    productsByBrand = mapOf(
                        "Shimano" to listOf(
                            AccessoryProductOption("Shimano", "Deore XT M8120 4-Piston Brakes + Ice-Tech", 31500, setOf(VehicleType.BICYCLE), "Servo-Wave downhill cooling fins"),
                            AccessoryProductOption("Shimano", "RT-MT800 Ice-Tech Freeza Rotors (Pair)", 9800, setOf(VehicleType.BICYCLE), "160/180mm centerlock heat-dissipating discs")
                        ),
                        "SRAM" to listOf(
                            AccessoryProductOption("SRAM", "Code RSC 4-Piston Trail Brake Set", 34000, setOf(VehicleType.BICYCLE), "Contact point adjust + CenterLine rotors")
                        ),
                        "Magura" to listOf(
                            AccessoryProductOption("Magura", "MT7 Pro Raceline Brake Pair", 39000, setOf(VehicleType.BICYCLE), "Carbotecture SL HC1 lever modulation")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Moto Calipers, Pads & Braided Lines",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Brembo", "EBC Brakes", "Galfer", "HEL Performance", "Vesrah"),
                    productsByBrand = mapOf(
                        "Brembo" to listOf(
                            AccessoryProductOption("Brembo", "RCS 19 Corsa Corta Master Cylinder", 28500, setOf(VehicleType.BIKE), "Adjustable N/S/R bite point feel"),
                            AccessoryProductOption("Brembo", "Stylema Monobloc Front Caliper Pair", 78000, setOf(VehicleType.BIKE), "Lightweight rapid-cooling superbike calipers"),
                            AccessoryProductOption("Brembo", "Serie Oro Floating Front Brake Disc", 24500, setOf(VehicleType.BIKE), "Precision CNC floating stainless rotor"),
                            AccessoryProductOption("Brembo", "SA Sintered Front Brake Pads", 4400, setOf(VehicleType.BIKE), "High-temp fade-resistant compound")
                        ),
                        "EBC Brakes" to listOf(
                            AccessoryProductOption("EBC Brakes", "Double-H Sintered Brake Pads", 3900, setOf(VehicleType.BIKE), "HH-rated wet & canyon stopping bite"),
                            AccessoryProductOption("EBC Brakes", "Vee-Rotor Contoured Front Brake Disc", 18500, setOf(VehicleType.BIKE), "Lightweight heat-treated stainless rotor")
                        ),
                        "Galfer" to listOf(
                            AccessoryProductOption("Galfer", "Wave Stainless Floating Brake Rotor", 21500, setOf(VehicleType.BIKE), "Laser-cut wave profile for cooler braking"),
                            AccessoryProductOption("Galfer", "FD Sintered Street/Track Pads", 4200, setOf(VehicleType.BIKE), "Consistent wet & dry progressive bite")
                        ),
                        "HEL Performance" to listOf(
                            AccessoryProductOption("HEL Performance", "Stainless Steel Braided Brake Lines", 8500, setOf(VehicleType.BIKE), "Zero hose expansion under track braking")
                        ),
                        "Vesrah" to listOf(
                            AccessoryProductOption("Vesrah", "RJL-ZZ Track Ceramic Brake Pads", 6800, setOf(VehicleType.BIKE), "Japanese race-spec initial bite")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Moto Chains & Sprockets",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("DID", "RK Takasago", "Rolon Brass", "Supersprox"),
                    productsByBrand = mapOf(
                        "DID" to listOf(
                            AccessoryProductOption("DID", "520 VX3 Gold X-Ring Chain", 6900, setOf(VehicleType.BIKE), "Low-friction long-life sealed links"),
                            AccessoryProductOption("DID", "525 ZVM-X2 Super Street X-Ring Chain", 11800, setOf(VehicleType.BIKE), "High-rigidity 1000cc+ superbike chain")
                        ),
                        "RK Takasago" to listOf(
                            AccessoryProductOption("RK Takasago", "520 XSOZ1 RX-Ring Heavy-Duty Chain", 7400, setOf(VehicleType.BIKE), "Japanese sealed RX-ring touring chain")
                        ),
                        "Rolon Brass" to listOf(
                            AccessoryProductOption("Rolon Brass", "Brass O-Ring Chain & Sprocket Kit", 3200, setOf(VehicleType.BIKE), "Corrosion-resistant touring kit")
                        ),
                        "Supersprox" to listOf(
                            AccessoryProductOption("Supersprox", "Stealth Bi-Metal Rear Sprocket", 5600, setOf(VehicleType.BIKE), "Alloy hub with hardened steel teeth")
                        )
                    )
                )
            )
        ),

        AccessoryCategory.NAVIGATION_MOUNT to AccessoryCategorySpec(
            category = AccessoryCategory.NAVIGATION_MOUNT,
            bannerTitle = "Navigation, Cycling Computers & Cockpit Tech",
            bannerSubtitle = "GPS cycling computers & power meters, damped phone mounts, and moto cockpit displays.",
            subCategories = listOf(
                AccessorySubCategorySpec(
                    name = "GPS Cycling Computers & Power Meters",
                    vehicleTypes = setOf(VehicleType.BICYCLE),
                    brands = listOf("Garmin", "Wahoo", "Bryton", "Favero"),
                    productsByBrand = mapOf(
                        "Garmin" to listOf(
                            AccessoryProductOption("Garmin", "Edge 1050 Color LCD Cycling Computer", 69990, setOf(VehicleType.BICYCLE), "Vivid 3.5\" display, built-in bell & GroupRide alerts"),
                            AccessoryProductOption("Garmin", "Edge 840 Solar GPS Computer", 54990, setOf(VehicleType.BICYCLE), "Touchscreen + buttons, ClimbPro & solar charging"),
                            AccessoryProductOption("Garmin", "Edge 540 ClimbPro Computer", 39990, setOf(VehicleType.BICYCLE), "Multi-band GNSS trail & road routing")
                        ),
                        "Wahoo" to listOf(
                            AccessoryProductOption("Wahoo", "ELEMNT ROAM V2 Dual-Band GPS", 38900, setOf(VehicleType.BICYCLE), "64-color anti-glare routing + Strava Live"),
                            AccessoryProductOption("Wahoo", "ELEMNT BOLT V2 Aero GPS Computer", 29900, setOf(VehicleType.BICYCLE), "Compact aero race computer with smart nav")
                        ),
                        "Bryton" to listOf(
                            AccessoryProductOption("Bryton", "Rider 750 SE Voice-Nav GPS", 22500, setOf(VehicleType.BICYCLE), "40-hour battery + indoor smart trainer control")
                        ),
                        "Favero" to listOf(
                            AccessoryProductOption("Favero", "Assioma DUO-Shi Dual Power Meter", 59000, setOf(VehicleType.BICYCLE), "+/- 1% IAV cycling power wattage pedals")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Phone, Out-Front & Action Cam Mounts",
                    vehicleTypes = setOf(VehicleType.BIKE, VehicleType.BICYCLE),
                    brands = listOf("Quad Lock", "Peak Design", "RAM Mounts", "Evotech Performance", "Bobo Gears", "Zana"),
                    productsByBrand = mapOf(
                        "Quad Lock" to listOf(
                            AccessoryProductOption("Quad Lock", "Pro Handlebar Mount + Vibration Dampener", 9400, setOf(VehicleType.BIKE), "OIS camera protection + weatherproof head"),
                            AccessoryProductOption("Quad Lock", "Weatherproof Wireless Charging Head", 7900, setOf(VehicleType.BIKE), "IP66 15W Qi wireless moto bar charger"),
                            AccessoryProductOption("Quad Lock", "Out Front Pro Bicycle Mount", 4900, setOf(VehicleType.BICYCLE), "Aero CNC aluminium 31.8mm bar mount")
                        ),
                        "Peak Design" to listOf(
                            AccessoryProductOption("Peak Design", "SlimLink Bar Mount (Moto / Cycle)", 10500, setOf(VehicleType.BIKE, VehicleType.BICYCLE), "Magnetic + mechanical SlimLink lock")
                        ),
                        "RAM Mounts" to listOf(
                            AccessoryProductOption("RAM Mounts", "Quick-Grip XL Claw Mount + U-Bolt", 5800, setOf(VehicleType.BIKE), "Lifetime-warranty ball & socket arm")
                        ),
                        "Evotech Performance" to listOf(
                            AccessoryProductOption("Evotech Performance", "SatNav / Quad Lock Cockpit Clamp Mount", 8200, setOf(VehicleType.BIKE), "Bike-specific CNC screen-bar bracket")
                        ),
                        "Bobo Gears" to listOf(
                            AccessoryProductOption("Bobo Gears", "BM14 Pro Vibration Dampener Holder", 2299, setOf(VehicleType.BIKE), "Anti-theft knob + waterproof silicon sleeve"),
                            AccessoryProductOption("Bobo Gears", "BM10 Pro Quick-Release Waterproof Charger Mount", 2999, setOf(VehicleType.BIKE), "QC3.0 USB + wireless charging metal grip"),
                            AccessoryProductOption("Bobo Gears", "BM4 Jaw-Grip Metal Mobile Holder", 1299, setOf(VehicleType.BIKE), "Rugged all-metal handlebar claw mount")
                        ),
                        "Zana" to listOf(
                            AccessoryProductOption("Zana", "Bike-Specific Aluminium GPS / Navigation Mount", 1999, setOf(VehicleType.BIKE), "Precision-bent aluminium bar positioning GPS/phone above instrument cluster"),
                            AccessoryProductOption("Zana", "Rugged Metal Phone Mount Holder", 999, setOf(VehicleType.BIKE), "Vibration-resistant metal clamp compatible with handlebars & GPS bars")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Moto Cockpit Displays & Adventure GPS",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Chigee", "Garmin", "Carpuride", "Aoocci"),
                    productsByBrand = mapOf(
                        "Chigee" to listOf(
                            AccessoryProductOption("Chigee", "AIO-5 Play CarPlay / Android Auto Display", 29900, setOf(VehicleType.BIKE), "IP68 5\" 1200-nit wireless CarPlay/AA cockpit"),
                            AccessoryProductOption("Chigee", "AIO-5 Lite CarPlay + Dual Dashcam", 39500, setOf(VehicleType.BIKE), "IP67 5\" IPS + BSD + TPMS integration"),
                            AccessoryProductOption("Chigee", "AIO-5 Lite + Tire Pressure Sensors Bundle", 44500, setOf(VehicleType.BIKE), "Full smart cockpit + Sony 1080p cams + TPMS")
                        ),
                        "Garmin" to listOf(
                            AccessoryProductOption("Garmin", "zūmo XT2 6\" Adventure SatNav", 54000, setOf(VehicleType.BIKE), "Offline topo GPX + glove-friendly screen")
                        ),
                        "Carpuride" to listOf(
                            AccessoryProductOption("Carpuride", "W702B 7\" Wireless Android Auto", 19500, setOf(VehicleType.BIKE), "Dual Bluetooth helmet audio passthrough")
                        ),
                        "Aoocci" to listOf(
                            AccessoryProductOption("Aoocci", "C6 Pro 6.25\" CarPlay + Dual Dashcam + TPMS", 18900, setOf(VehicleType.BIKE), "IP67 anti-theft bracket + 1080p loop cam")
                        )
                    )
                )
            )
        ),

        AccessoryCategory.RECOVERY_OFFROAD to AccessoryCategorySpec(
            category = AccessoryCategory.RECOVERY_OFFROAD,
            bannerTitle = "Tools, Trail Repair & Bikepacking Kit",
            bannerSubtitle = "Cycling multitools, mini pumps, tubeless plug kits, U-locks & portable inflators.",
            subCategories = listOf(
                AccessorySubCategorySpec(
                    name = "Bicycle Multitools, Mini Pumps & Tubeless Plugs",
                    vehicleTypes = setOf(VehicleType.BICYCLE),
                    brands = listOf("Topeak", "Lezyne", "Park Tool", "OneUp Components", "Dynaplug"),
                    productsByBrand = mapOf(
                        "Topeak" to listOf(
                            AccessoryProductOption("Topeak", "Alien X 34-Function Multitool", 4800, setOf(VehicleType.BICYCLE), "Chain tool, Torx, power-link pliers & hex"),
                            AccessoryProductOption("Topeak", "JoeBlow Sport III Floor Pump", 4200, setOf(VehicleType.BICYCLE), "TwinHead Presta/Schrader 160 PSI shop pump")
                        ),
                        "Lezyne" to listOf(
                            AccessoryProductOption("Lezyne", "Pocket Drive Pro Mini Pump", 3900, setOf(VehicleType.BICYCLE), "CNC alloy 160 PSI frame-mount pump"),
                            AccessoryProductOption("Lezyne", "Super V23 Stainless Multitool", 4600, setOf(VehicleType.BICYCLE), "Anti-corrosion 23-bit + tubeless reamer")
                        ),
                        "Park Tool" to listOf(
                            AccessoryProductOption("Park Tool", "IB-3 I-Beam Trail Multitool", 2950, setOf(VehicleType.BICYCLE), "Folded spoke wrench + 1.5–8mm hex")
                        ),
                        "OneUp Components" to listOf(
                            AccessoryProductOption("OneUp Components", "EDC V2 Steerer Tube Tool System", 7200, setOf(VehicleType.BICYCLE), "Hidden fork-steerer 20-function trail kit")
                        ),
                        "Dynaplug" to listOf(
                            AccessoryProductOption("Dynaplug", "Racer Pro Tubeless Tyre Repair", 4900, setOf(VehicleType.BICYCLE), "Twin-tipped brass plug gun for trail cuts")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Locks, Inflators & Roadside Recovery",
                    vehicleTypes = setOf(VehicleType.BICYCLE, VehicleType.BIKE),
                    brands = listOf("Kryptonite", "ABUS", "Xena", "Michelin", "Grand Pitstop", "Zana"),
                    productsByBrand = mapOf(
                        "Kryptonite" to listOf(
                            AccessoryProductOption("Kryptonite", "Evolution Mini-7 U-Lock + Flex Cable", 7900, setOf(VehicleType.BICYCLE), "13mm hardened MAX-Performance steel shackle")
                        ),
                        "ABUS" to listOf(
                            AccessoryProductOption("ABUS", "Bordo Granit XPlus 6500 Folding Lock", 11900, setOf(VehicleType.BICYCLE), "5.5mm steel bars + frame holster"),
                            AccessoryProductOption("ABUS", "Granit Detecto XPlus 8077 Alarm Disc Lock", 19500, setOf(VehicleType.BIKE), "13.5mm hardened bolt + 3D motion 100dB alarm")
                        ),
                        "Xena" to listOf(
                            AccessoryProductOption("Xena", "XX14 Bluetooth 120dB Alarm Disc Lock", 11500, setOf(VehicleType.BIKE), "14mm carbide-reinforced pin + app sensitivity")
                        ),
                        "Michelin" to listOf(
                            AccessoryProductOption("Michelin", "Rechargeable Digital Tyre Inflator", 3800, setOf(VehicleType.BIKE, VehicleType.BICYCLE), "Compact Presta/Schrader preset air-up tool")
                        ),
                        "Grand Pitstop" to listOf(
                            AccessoryProductOption("Grand Pitstop", "Tubeless Puncture Gun + CO2 Kit", 2499, setOf(VehicleType.BIKE), "Mushroom plug + rapid inflation canisters"),
                            AccessoryProductOption("Grand Pitstop", "Heavy-Duty Rear Paddock Stand", 3999, setOf(VehicleType.BIKE), "L-clamp & spool adapters for chain care"),
                            AccessoryProductOption("Grand Pitstop", "Portable Digital Tyre Inflator", 2899, setOf(VehicleType.BIKE, VehicleType.BICYCLE), "Auto-cutoff 150 PSI USB-C compressor")
                        ),
                        "Zana" to listOf(
                            AccessoryProductOption("Zana", "Universal Rear Paddock Stand", 3999, setOf(VehicleType.BIKE), "Heavy-duty tubular steel workshop lift stand with dual castor wheels & spool hooks")
                        )
                    )
                )
            )
        ),

        AccessoryCategory.STYLING_DETAILING to AccessoryCategorySpec(
            category = AccessoryCategory.STYLING_DETAILING,
            bannerTitle = "Styling, Bar Tape & Frame Protection",
            bannerSubtitle = "Cycling bar tapes, magnetic bottle cages, tail tidies & self-healing PPF wraps.",
            subCategories = listOf(
                AccessorySubCategorySpec(
                    name = "Bar Tape, Bottle Cages & Ceramic Bike Care",
                    vehicleTypes = setOf(VehicleType.BICYCLE),
                    brands = listOf("Supacaz", "Lizard Skins", "Fidlock", "Arundel", "Muc-Off"),
                    productsByBrand = mapOf(
                        "Supacaz" to listOf(
                            AccessoryProductOption("Supacaz", "Super Sticky Kush Star Fade Bar Tape", 3600, setOf(VehicleType.BICYCLE), "HydroActiv PU anti-slip cushion + alloy plugs")
                        ),
                        "Lizard Skins" to listOf(
                            AccessoryProductOption("Lizard Skins", "DSP V2 2.5mm Cushion Bar Tape", 3800, setOf(VehicleType.BICYCLE), "DuraSoft polymer endurance road/gravel grip")
                        ),
                        "Fidlock" to listOf(
                            AccessoryProductOption("Fidlock", "Twist Magnetic Bottle + Base 600ml", 4200, setOf(VehicleType.BICYCLE), "Snap-twist frame cage for compact geometry")
                        ),
                        "Arundel" to listOf(
                            AccessoryProductOption("Arundel", "Mandible Matte Carbon Bottle Cage", 5800, setOf(VehicleType.BICYCLE), "28g gravel-proof bottle retention")
                        ),
                        "Muc-Off" to listOf(
                            AccessoryProductOption("Muc-Off", "Nano Tech Cleaner + Ceramic Frame Kit", 4900, setOf(VehicleType.BICYCLE), "Biodegradable matte/gloss hydrophobic coat"),
                            AccessoryProductOption("Muc-Off", "C3 Ceramic Wet / Dry Chain Lube + Brush Kit", 2950, setOf(VehicleType.BICYCLE), "Boron nitride ultra-low friction drivetrain care")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "Tail Tidy & Fender Eliminators",
                    vehicleTypes = setOf(VehicleType.BIKE),
                    brands = listOf("Evotech Performance", "R&G Racing", "Puig", "Zana", "Moto Torque", "Auto Engina"),
                    productsByBrand = mapOf(
                        "Evotech Performance" to listOf(
                            AccessoryProductOption("Evotech Performance", "CNC Aluminium Tail Tidy", 10900, setOf(VehicleType.BIKE), "Plug-n-play LED plate light + OEM indicator fit"),
                            AccessoryProductOption("Evotech Performance", "Paddock Stand Bobbins + Exhaust Hanger", 7800, setOf(VehicleType.BIKE), "CNC black alloy pillion-peg delete kit")
                        ),
                        "R&G Racing" to listOf(
                            AccessoryProductOption("R&G Racing", "Fender Eliminator Kit", 9800, setOf(VehicleType.BIKE), "Lightweight powder-coated bracket")
                        ),
                        "Puig" to listOf(
                            AccessoryProductOption("Puig", "License Support Tail Tidy", 8700, setOf(VehicleType.BIKE), "Adjustable plate angle + reflector bracket")
                        ),
                        "Zana" to listOf(
                            AccessoryProductOption("Zana", "Compact Tail Tidy + Indicator Mount", 1899, setOf(VehicleType.BIKE), "Laser-cut powder-coated steel fender eliminator supporting OEM/aftermarket indicators"),
                            AccessoryProductOption("Zana", "Front Mudguard Riser Kit", 999, setOf(VehicleType.BIKE), "Powder-coated steel / SS front fender lift spacers preventing trail mud clogging")
                        ),
                        "Moto Torque" to listOf(
                            AccessoryProductOption("Moto Torque", "Compact Fender Eliminator", 1899, setOf(VehicleType.BIKE), "Laser-cut steel plate holder + LED mount")
                        ),
                        "Auto Engina" to listOf(
                            AccessoryProductOption("Auto Engina", "Powder-Coated Tail Tidy", 1799, setOf(VehicleType.BIKE), "Direct-fit stock indicator compatible bracket")
                        )
                    )
                ),
                AccessorySubCategorySpec(
                    name = "PPF & Ceramic Paint Protection",
                    vehicleTypes = setOf(VehicleType.BIKE, VehicleType.BICYCLE),
                    brands = listOf("XPEL", "Llumar", "3M India", "Garware Hi-Tech", "Motul"),
                    productsByBrand = mapOf(
                        "XPEL" to listOf(
                            AccessoryProductOption("XPEL", "Ultimate Plus Self-Healing PPF", 32000, setOf(VehicleType.BIKE, VehicleType.BICYCLE), "8-mil clear stone-chip protection wrap")
                        ),
                        "Llumar" to listOf(
                            AccessoryProductOption("Llumar", "Valor Matte / Gloss PPF + Ceramic", 28000, setOf(VehicleType.BIKE, VehicleType.BICYCLE), "Hydrophobic UV-resistant topcoat")
                        ),
                        "3M India" to listOf(
                            AccessoryProductOption("3M India", "Scotchgard Pro Series 200 PPF", 24500, setOf(VehicleType.BIKE, VehicleType.BICYCLE), "8-mil stain-resistant self-healing urethane")
                        ),
                        "Garware Hi-Tech" to listOf(
                            AccessoryProductOption("Garware Hi-Tech", "Plus Self-Healing TPU PPF", 18500, setOf(VehicleType.BIKE, VehicleType.BICYCLE), "Made-in-India hydrophobic gloss/matte wrap")
                        ),
                        "Motul" to listOf(
                            AccessoryProductOption("Motul", "MC Care Complete Wash, Wax & Chain Care Kit", 2650, setOf(VehicleType.BIKE), "C1/C2 chain care + E2 Moto Wash + E9 Shine")
                        )
                    )
                )
            )
        )
    )

    fun categoriesFor(vehicleType: VehicleType? = null): List<AccessoryCategory> =
        AccessoryCategory.entries.filter { cat ->
            when (vehicleType) {
                VehicleType.BIKE -> cat.supportsBike && specsByCategory[cat]?.subCategories?.any { VehicleType.BIKE in it.vehicleTypes } == true
                VehicleType.BICYCLE -> cat.supportsBicycle && specsByCategory[cat]?.subCategories?.any { VehicleType.BICYCLE in it.vehicleTypes } == true
                null -> true
            }
        }

    fun specFor(category: AccessoryCategory): AccessoryCategorySpec =
        specsByCategory.getValue(category)

    fun subCategoriesFor(category: AccessoryCategory, vehicleType: VehicleType? = null): List<AccessorySubCategorySpec> {
        val all = specFor(category).subCategories
        if (vehicleType == null) return all
        return all.filter { vehicleType in it.vehicleTypes }.ifEmpty { all }
    }

    fun brandsFor(category: AccessoryCategory, subCategoryName: String, vehicleType: VehicleType? = null): List<String> {
        val sub = subCategoriesFor(category, vehicleType).find { it.name == subCategoryName }
            ?: subCategoriesFor(category, vehicleType).firstOrNull()
            ?: return emptyList()
        if (vehicleType == null) return sub.brands
        val matchingBrands = sub.brands.filter { brand ->
            sub.productsByBrand[brand]?.any { vehicleType in it.vehicleTypes } == true
        }
        return matchingBrands.ifEmpty { sub.brands }
    }

    fun productsFor(
        category: AccessoryCategory,
        subCategoryName: String,
        brand: String,
        vehicleType: VehicleType? = null
    ): List<AccessoryProductOption> {
        val sub = subCategoriesFor(category, vehicleType).find { it.name == subCategoryName }
            ?: subCategoriesFor(category, vehicleType).firstOrNull()
            ?: return emptyList()
        val list = sub.productsByBrand[brand].orEmpty()
        if (vehicleType == null) return list
        return list.filter { vehicleType in it.vehicleTypes }.ifEmpty { list }
    }

    private val photoPresetsByCategory: Map<AccessoryCategory, List<AccessoryPhotoPreset>> = mapOf(
        AccessoryCategory.PROTECTION_ARMOR to listOf(
            AccessoryPhotoPreset("Tubular Crash Bars", "rc://acc_crash_bars"),
            AccessoryPhotoPreset("Alloy Bash Plate", "rc://acc_bash_plate"),
            AccessoryPhotoPreset("Handguards & Sliders", "rc://acc_handguards"),
            AccessoryPhotoPreset("Frame & Mudguard Armor", "rc://acc_frame_guard")
        ),
        AccessoryCategory.LIGHTING_ELECTRICAL to listOf(
            AccessoryPhotoPreset("Aux Fog Pods", "rc://acc_aux_pods"),
            AccessoryPhotoPreset("Cycling Radar & Light", "rc://acc_led_headlight"),
            AccessoryPhotoPreset("CANsmart & Relay Kit", "rc://acc_wiring_horn")
        ),
        AccessoryCategory.EXHAUST_PERFORMANCE to listOf(
            AccessoryPhotoPreset("Titanium Slip-On", "rc://acc_exhaust_ti"),
            AccessoryPhotoPreset("High-Flow Air Filter", "rc://acc_air_filter"),
            AccessoryPhotoPreset("ECU Quick-Tuner", "rc://acc_ecu_tuner")
        ),
        AccessoryCategory.SUSPENSION_CHASSIS to listOf(
            AccessoryPhotoPreset("MTB Fork & Dropper", "rc://acc_mtb_fork"),
            AccessoryPhotoPreset("Monoshock & Cartridges", "rc://acc_coilovers"),
            AccessoryPhotoPreset("Steering Damper", "rc://acc_steering_damper")
        ),
        AccessoryCategory.TYRES_WHEELS to listOf(
            AccessoryPhotoPreset("Gravel & MTB Tubeless", "rc://acc_bicycle_tyres"),
            AccessoryPhotoPreset("Carbon Wheelset", "rc://acc_carbon_wheels"),
            AccessoryPhotoPreset("Moto ADV & Sport Rubber", "rc://acc_track_tyres")
        ),
        AccessoryCategory.LUGGAGE_RACKS to listOf(
            AccessoryPhotoPreset("Aluminium Panniers", "rc://acc_panniers"),
            AccessoryPhotoPreset("Modular Tail Rack", "rc://acc_tail_rack"),
            AccessoryPhotoPreset("Bikepacking Frame Bag", "rc://acc_bikepacking")
        ),
        AccessoryCategory.ERGONOMICS_CONTROLS to listOf(
            AccessoryPhotoPreset("Touring Windscreen", "rc://acc_windscreen"),
            AccessoryPhotoPreset("Ergonomic Saddle & Seat", "rc://acc_comfort_seat"),
            AccessoryPhotoPreset("Pedals, Bars & Rearsets", "rc://acc_rearsets")
        ),
        AccessoryCategory.BRAKING_DRIVETRAIN to listOf(
            AccessoryPhotoPreset("Disc Caliper & Rotors", "rc://acc_brake_caliper"),
            AccessoryPhotoPreset("Chain & Groupset Kit", "rc://acc_chain_sprocket"),
            AccessoryPhotoPreset("Steel Braided Lines", "rc://acc_braided_lines")
        ),
        AccessoryCategory.NAVIGATION_MOUNT to listOf(
            AccessoryPhotoPreset("Out-Front / Phone Mount", "rc://acc_phone_mount"),
            AccessoryPhotoPreset("GPS Cycling Computer", "rc://acc_cyclocomp"),
            AccessoryPhotoPreset("Moto GPS & Dashcam", "rc://acc_dashcam")
        ),
        AccessoryCategory.RECOVERY_OFFROAD to listOf(
            AccessoryPhotoPreset("Trail Multitool & Plug", "rc://acc_multitool"),
            AccessoryPhotoPreset("U-Lock & Frame Lock", "rc://acc_bike_lock"),
            AccessoryPhotoPreset("Mini Pump & Inflator", "rc://acc_air_compressor")
        ),
        AccessoryCategory.STYLING_DETAILING to listOf(
            AccessoryPhotoPreset("CNC Tail Tidy", "rc://acc_tail_tidy"),
            AccessoryPhotoPreset("Self-Healing PPF", "rc://acc_ppf_wrap"),
            AccessoryPhotoPreset("Bar Tape & Bottle Cages", "rc://acc_bar_tape")
        )
    )

    fun photoPresetsFor(category: AccessoryCategory): List<AccessoryPhotoPreset> =
        photoPresetsByCategory[category].orEmpty()

    val allDefaultSpecs: List<AccessoryCategorySpec> by lazy {
        AccessoryCategory.entries.mapIndexed { index, cat ->
            specsByCategory.getValue(cat).copy(
                id = cat.name,
                label = cat.label,
                iconKey = cat.name,
                photoPresets = photoPresetsByCategory[cat].orEmpty(),
                sortOrder = index,
                isActive = true
            )
        }
    }

    fun defaultTaxonomy(): AccessoryTaxonomyCatalog = AccessoryTaxonomyCatalog(
        id = "accessory_taxonomy",
        title = "Mods & Accessories Master Taxonomy",
        version = DEFAULT_TAXONOMY_VERSION,
        catalogRevision = CATALOG_REVISION,
        categories = allDefaultSpecs,
        storePresets = defaultStorePresets,
        isSyncedFromCloud = false
    )
}
