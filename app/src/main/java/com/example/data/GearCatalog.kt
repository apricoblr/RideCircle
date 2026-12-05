package com.example.data

data class GearPhotoPreset(
    val label: String,
    val uri: String
)

data class GearStorePreset(
    val name: String,
    val website: String,
    val isOnline: Boolean
)

data class GearProductDetail(
    val brand: String,
    val model: String,
    val spec1: String = "",
    val spec2: String = "",
    val priceInr: Int = 0,
    val highlights: String = "",
    val featureTags: List<String> = emptyList()
)

enum class GearTaxonomyField(val label: String) {
    BRAND("Brand"),
    MODEL("Model"),
    SIZE("Size / Capacity"),
    SPEC1("Primary Spec"),
    SPEC2("Secondary Spec"),
    FEATURE_TAG("Feature Tag"),
    CONDITION("Condition"),
    PHOTO_PRESET("Photo Preset")
}

data class GearCategoryFormSpec(
    val category: GearCategory = GearCategory.HELMET,
    val bannerTitle: String,
    val bannerSubtitle: String,
    val nameLabel: String,
    val namePlaceholder: String,
    val brands: List<String>,
    val sizeLabel: String,
    val sizeOptions: List<String>,
    val spec1Label: String,
    val spec1Options: List<String>,
    val spec2Label: String,
    val spec2Options: List<String>,
    val featureTags: List<String>,
    val conditions: List<String>,
    val expiryLabel: String? = null,
    val modelSuggestionsByBrand: Map<String, List<String>> = emptyMap(),
    val dummyPhotoPresets: List<GearPhotoPreset> = emptyList(),
    val id: String = category.name,
    val label: String = category.label,
    val iconKey: String = category.name,
    val sortOrder: Int = category.ordinal,
    val isActive: Boolean = true,
    val productDetails: List<GearProductDetail> = emptyList()
) {
    val isBuiltIn: Boolean
        get() = GearCategory.entries.any { it.name.equals(id, ignoreCase = true) }

    fun productDetailsForBrand(brand: String): List<GearProductDetail> {
        val clean = brand.trim()
        if (clean.isEmpty()) return productDetails
        return productDetails.filter { it.brand.equals(clean, ignoreCase = true) }
    }

    fun productDetailFor(brand: String, model: String): GearProductDetail? {
        val b = brand.trim()
        val m = model.trim()
        if (m.isEmpty()) return null
        return productDetails.firstOrNull {
            it.model.equals(m, ignoreCase = true) && (b.isEmpty() || it.brand.equals(b, ignoreCase = true))
        }
    }
}

data class GearTaxonomyCatalog(
    val id: String = "gear_taxonomy",
    val title: String = "Riding Gear Master Taxonomy",
    val version: Int = GearBrandProductCatalog.CATALOG_REVISION,
    val catalogRevision: Int = GearBrandProductCatalog.CATALOG_REVISION,
    val categories: List<GearCategoryFormSpec> = GearCatalog.allDefaultSpecs,
    val storePresets: List<GearStorePreset> = GearCatalog.defaultStorePresets,
    val isSyncedFromCloud: Boolean = false,
    val updatedBy: String = "",
    val updatedAtMs: Long = 0L
) {
    val activeCategories: List<GearCategoryFormSpec>
        get() = categories.filter { it.isActive }.sortedBy { it.sortOrder }.ifEmpty { GearCatalog.allDefaultSpecs }

    val allCategoriesSorted: List<GearCategoryFormSpec>
        get() = categories.sortedBy { it.sortOrder }

    val totalBrandsCount: Int
        get() = categories.sumOf { it.brands.size }

    val totalModelsCount: Int
        get() = categories.sumOf { spec ->
            val fromMap = spec.modelSuggestionsByBrand.values.sumOf { it.size }
            maxOf(fromMap, spec.productDetails.size)
        }

    val totalProductDetailsCount: Int
        get() = categories.sumOf { it.productDetails.size }

    fun specForId(categoryId: String): GearCategoryFormSpec {
        val normalized = categoryId.trim()
        return categories.firstOrNull { it.id.equals(normalized, ignoreCase = true) }
            ?: categories.firstOrNull { it.label.equals(normalized, ignoreCase = true) }
            ?: runCatching { GearCatalog.specFor(GearCategory.valueOf(normalized.uppercase())) }.getOrNull()
            ?: activeCategories.first()
    }

    fun specFor(category: GearCategory): GearCategoryFormSpec = specForId(category.name)

    fun brandsFor(categoryId: String): List<String> = specForId(categoryId).brands

    fun modelSuggestionsFor(categoryId: String, brand: String): List<String> {
        val spec = specForId(categoryId)
        val fromMap = spec.modelSuggestionsByBrand[brand]
            ?: spec.modelSuggestionsByBrand.entries.firstOrNull { it.key.equals(brand.trim(), ignoreCase = true) }?.value
            ?: emptyList()
        val fromDetails = spec.productDetailsForBrand(brand).map { it.model }
        return (fromMap + fromDetails).distinctBy { it.lowercase() }
    }

    fun productDetailsFor(categoryId: String, brand: String = ""): List<GearProductDetail> =
        specForId(categoryId).productDetailsForBrand(brand)

    fun productDetailFor(categoryId: String, brand: String, model: String): GearProductDetail? =
        specForId(categoryId).productDetailFor(brand, model)

    fun photoPresetsFor(categoryId: String): List<GearPhotoPreset> = specForId(categoryId).dummyPhotoPresets

    fun withCategoryUpserted(spec: GearCategoryFormSpec): GearTaxonomyCatalog {
        val cleanId = GearCatalog.normalizeCategoryId(spec.id.ifBlank { spec.label })
        val normalizedSpec = spec.copy(
            id = cleanId,
            label = spec.label.trim().ifBlank { cleanId },
            bannerTitle = spec.bannerTitle.trim().ifBlank { "${spec.label.trim()} Profile" },
            bannerSubtitle = spec.bannerSubtitle.trim().ifBlank { "Track specs, sizing, condition, and purchase source." },
            nameLabel = spec.nameLabel.trim().ifBlank { "${spec.label.trim()} Model *" },
            namePlaceholder = spec.namePlaceholder.trim().ifBlank { "Enter ${spec.label.trim().lowercase()} model" },
            sizeLabel = spec.sizeLabel.trim().ifBlank { "Size" },
            spec1Label = spec.spec1Label.trim().ifBlank { "Primary Spec" },
            spec2Label = spec.spec2Label.trim().ifBlank { "Secondary Spec" },
            brands = spec.brands.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
            sizeOptions = spec.sizeOptions.map { it.trim() }.filter { it.isNotEmpty() }.distinct().ifEmpty { listOf("Standard", "S", "M", "L", "XL") },
            spec1Options = spec.spec1Options.map { it.trim() }.filter { it.isNotEmpty() }.distinct().ifEmpty { listOf("Standard") },
            spec2Options = spec.spec2Options.map { it.trim() }.filter { it.isNotEmpty() }.distinct().ifEmpty { listOf("All-Season") },
            featureTags = spec.featureTags.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
            conditions = spec.conditions.map { it.trim() }.filter { it.isNotEmpty() }.distinct().ifEmpty { listOf("Brand New", "Like New", "Good") }
        )
        val exists = categories.any { it.id.equals(cleanId, ignoreCase = true) }
        val nextCategories = if (exists) {
            categories.map { if (it.id.equals(cleanId, ignoreCase = true)) normalizedSpec else it }
        } else {
            categories + normalizedSpec.copy(sortOrder = (categories.maxOfOrNull { it.sortOrder } ?: -1) + 1)
        }
        return copy(categories = nextCategories, version = version + 1)
    }

    fun withCategoryRemoved(categoryId: String): GearTaxonomyCatalog {
        val target = categories.firstOrNull { it.id.equals(categoryId, ignoreCase = true) } ?: return this
        val next = if (target.isBuiltIn) {
            categories.map { if (it.id.equals(categoryId, ignoreCase = true)) it.copy(isActive = false) else it }
        } else {
            categories.filterNot { it.id.equals(categoryId, ignoreCase = true) }
        }
        return copy(categories = next, version = version + 1)
    }

    fun withOptionAdded(
        categoryId: String,
        field: GearTaxonomyField,
        rawValue: String,
        brandForModel: String = "",
        photoPresetUri: String = ""
    ): GearTaxonomyCatalog {
        val value = rawValue.trim()
        if (value.isEmpty()) return this
        val next = categories.map { spec ->
            if (!spec.id.equals(categoryId, ignoreCase = true)) return@map spec
            when (field) {
                GearTaxonomyField.BRAND ->
                    spec.copy(brands = (spec.brands + value).distinctBy { it.lowercase() })
                GearTaxonomyField.MODEL -> {
                    val brandKey = brandForModel.trim()
                    if (brandKey.isEmpty()) spec else {
                        val existingKey = spec.modelSuggestionsByBrand.keys
                            .firstOrNull { it.equals(brandKey, ignoreCase = true) } ?: brandKey
                        val currentModels = spec.modelSuggestionsByBrand[existingKey].orEmpty()
                        val updatedMap = spec.modelSuggestionsByBrand.toMutableMap()
                        updatedMap[existingKey] = (currentModels + value).distinctBy { it.lowercase() }
                        val updatedBrands = (spec.brands + existingKey).distinctBy { it.lowercase() }
                        spec.copy(brands = updatedBrands, modelSuggestionsByBrand = updatedMap)
                    }
                }
                GearTaxonomyField.SIZE ->
                    spec.copy(sizeOptions = (spec.sizeOptions + value).distinctBy { it.lowercase() })
                GearTaxonomyField.SPEC1 ->
                    spec.copy(spec1Options = (spec.spec1Options + value).distinctBy { it.lowercase() })
                GearTaxonomyField.SPEC2 ->
                    spec.copy(spec2Options = (spec.spec2Options + value).distinctBy { it.lowercase() })
                GearTaxonomyField.FEATURE_TAG ->
                    spec.copy(featureTags = (spec.featureTags + value).distinctBy { it.lowercase() })
                GearTaxonomyField.CONDITION ->
                    spec.copy(conditions = (spec.conditions + value).distinctBy { it.lowercase() })
                GearTaxonomyField.PHOTO_PRESET -> {
                    val uri = photoPresetUri.trim().ifBlank { "rc://gear/${spec.id.lowercase()}_${value.lowercase().replace(Regex("[^a-z0-9]+"), "_")}" }
                    val preset = GearPhotoPreset(label = value, uri = uri)
                    spec.copy(dummyPhotoPresets = (spec.dummyPhotoPresets + preset).distinctBy { it.uri })
                }
            }
        }
        return copy(categories = next, version = version + 1)
    }

    fun withProductDetailUpserted(
        categoryId: String,
        detail: GearProductDetail,
        previousModel: String? = null
    ): GearTaxonomyCatalog {
        val cleanBrand = detail.brand.trim()
        val cleanModel = detail.model.trim()
        val oldModel = previousModel?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanBrand.isEmpty() || cleanModel.isEmpty()) return this
        val cleanDetail = detail.copy(
            brand = cleanBrand,
            model = cleanModel,
            spec1 = detail.spec1.trim(),
            spec2 = detail.spec2.trim(),
            priceInr = detail.priceInr.coerceAtLeast(0),
            highlights = detail.highlights.trim(),
            featureTags = detail.featureTags.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        )
        val next = categories.map { spec ->
            if (!spec.id.equals(categoryId, ignoreCase = true)) return@map spec
            val existingBrandKey = spec.brands.firstOrNull { it.equals(cleanBrand, ignoreCase = true) } ?: cleanBrand
            val updatedBrands = (spec.brands + existingBrandKey).distinctBy { it.lowercase() }
            val updatedMap = spec.modelSuggestionsByBrand.toMutableMap()
            val mapKey = updatedMap.keys.firstOrNull { it.equals(existingBrandKey, ignoreCase = true) } ?: existingBrandKey
            val existingModels = updatedMap[mapKey].orEmpty()
            updatedMap[mapKey] = if (oldModel != null && !oldModel.equals(cleanModel, ignoreCase = true)) {
                existingModels
                    .map { if (it.equals(oldModel, ignoreCase = true)) cleanModel else it }
                    .let { list -> if (list.any { it.equals(cleanModel, ignoreCase = true) }) list else list + cleanModel }
                    .distinctBy { it.lowercase() }
            } else {
                (existingModels + cleanModel).distinctBy { it.lowercase() }
            }
            val filteredDetails = spec.productDetails.filterNot {
                it.brand.equals(existingBrandKey, ignoreCase = true) && (
                    it.model.equals(cleanModel, ignoreCase = true) ||
                        (oldModel != null && it.model.equals(oldModel, ignoreCase = true))
                    )
            }
            val nextSpec1 = if (cleanDetail.spec1.isNotEmpty()) (spec.spec1Options + cleanDetail.spec1).distinctBy { it.lowercase() } else spec.spec1Options
            val nextSpec2 = if (cleanDetail.spec2.isNotEmpty()) (spec.spec2Options + cleanDetail.spec2).distinctBy { it.lowercase() } else spec.spec2Options
            spec.copy(
                brands = updatedBrands,
                spec1Options = nextSpec1,
                spec2Options = nextSpec2,
                modelSuggestionsByBrand = updatedMap,
                productDetails = filteredDetails + cleanDetail.copy(brand = existingBrandKey)
            )
        }
        return copy(categories = next, version = version + 1)
    }

    fun withOptionRemoved(
        categoryId: String,
        field: GearTaxonomyField,
        value: String,
        brandForModel: String = ""
    ): GearTaxonomyCatalog {
        val next = categories.map { spec ->
            if (!spec.id.equals(categoryId, ignoreCase = true)) return@map spec
            when (field) {
                GearTaxonomyField.BRAND -> {
                    val remaining = spec.brands.filterNot { it.equals(value, ignoreCase = true) }
                    val updatedModels = spec.modelSuggestionsByBrand.filterKeys { !it.equals(value, ignoreCase = true) }
                    val updatedDetails = spec.productDetails.filterNot { it.brand.equals(value, ignoreCase = true) }
                    spec.copy(brands = remaining, modelSuggestionsByBrand = updatedModels, productDetails = updatedDetails)
                }
                GearTaxonomyField.MODEL -> {
                    val existingKey = spec.modelSuggestionsByBrand.keys
                        .firstOrNull { it.equals(brandForModel.trim(), ignoreCase = true) } ?: brandForModel.trim()
                    val updatedModels = spec.modelSuggestionsByBrand.toMutableMap()
                    val remaining = updatedModels[existingKey].orEmpty().filterNot { it.equals(value, ignoreCase = true) }
                    if (remaining.isEmpty()) updatedModels.remove(existingKey) else updatedModels[existingKey] = remaining
                    val updatedDetails = spec.productDetails.filterNot {
                        it.brand.equals(brandForModel.trim(), ignoreCase = true) && it.model.equals(value, ignoreCase = true)
                    }
                    spec.copy(modelSuggestionsByBrand = updatedModels, productDetails = updatedDetails)
                }
                GearTaxonomyField.SIZE -> spec.copy(sizeOptions = spec.sizeOptions.filterNot { it.equals(value, ignoreCase = true) })
                GearTaxonomyField.SPEC1 -> spec.copy(spec1Options = spec.spec1Options.filterNot { it.equals(value, ignoreCase = true) })
                GearTaxonomyField.SPEC2 -> spec.copy(spec2Options = spec.spec2Options.filterNot { it.equals(value, ignoreCase = true) })
                GearTaxonomyField.FEATURE_TAG -> spec.copy(featureTags = spec.featureTags.filterNot { it.equals(value, ignoreCase = true) })
                GearTaxonomyField.CONDITION -> spec.copy(conditions = spec.conditions.filterNot { it.equals(value, ignoreCase = true) })
                GearTaxonomyField.PHOTO_PRESET -> spec.copy(dummyPhotoPresets = spec.dummyPhotoPresets.filterNot { it.uri == value || it.label.equals(value, ignoreCase = true) })
            }
        }
        return copy(categories = next, version = version + 1)
    }

    fun withStorePresetAdded(preset: GearStorePreset): GearTaxonomyCatalog {
        val cleanName = preset.name.trim()
        if (cleanName.isEmpty()) return this
        val clean = preset.copy(name = cleanName, website = preset.website.trim())
        val next = (storePresets.filterNot { it.name.equals(cleanName, ignoreCase = true) } + clean)
        return copy(storePresets = next, version = version + 1)
    }

    fun withStorePresetRemoved(storeName: String): GearTaxonomyCatalog =
        copy(storePresets = storePresets.filterNot { it.name.equals(storeName, ignoreCase = true) }, version = version + 1)

    /**
     * Merges a newer default catalog (new categories, top brands, product details, and stores)
     * into an existing cloud taxonomy while preserving all custom admin additions, updating
     * official specs/MRPs for built-in products, and pruning superseded legacy aliases so no
     * duplicate entries exist in Firestore.
     */
    fun mergeWithDefaults(defaults: GearTaxonomyCatalog): GearTaxonomyCatalog {
        val isRevisionUpgrade = catalogRevision < defaults.catalogRevision
        val byId = LinkedHashMap<String, GearCategoryFormSpec>()
        defaults.allCategoriesSorted.forEach { def -> byId[def.id] = def }
        allCategoriesSorted.forEach { existing ->
            val def = byId[existing.id]
            if (def == null) {
                byId[existing.id] = existing.copy(sortOrder = byId.size)
            } else {
                val supersededForCat = GearBrandProductCatalog.legacySupersededModelsByCategory[existing.id].orEmpty()
                fun isSuperseded(brand: String, model: String): Boolean {
                    val obsoleteModels = supersededForCat[brand.trim().lowercase()] ?: return false
                    return model.trim().lowercase() in obsoleteModels
                }

                val mergedDetails = LinkedHashMap<String, GearProductDetail>()
                if (isRevisionUpgrade) {
                    // Existing custom entries first (excluding superseded aliases), then official defaults
                    // overwrite stale specs/MRPs for matching (brand, model) keys with zero duplicates.
                    existing.productDetails.forEach { d ->
                        if (!isSuperseded(d.brand, d.model)) {
                            mergedDetails["${d.brand.trim().lowercase()}::${d.model.trim().lowercase()}"] = d
                        }
                    }
                    def.productDetails.forEach { d ->
                        mergedDetails["${d.brand.trim().lowercase()}::${d.model.trim().lowercase()}"] = d
                    }
                } else {
                    // Same revision: keep official defaults + preserve admin edits on top, still pruning legacy aliases.
                    def.productDetails.forEach { d ->
                        mergedDetails["${d.brand.trim().lowercase()}::${d.model.trim().lowercase()}"] = d
                    }
                    existing.productDetails.forEach { d ->
                        if (!isSuperseded(d.brand, d.model)) {
                            mergedDetails["${d.brand.trim().lowercase()}::${d.model.trim().lowercase()}"] = d
                        }
                    }
                }

                val mergedModels = LinkedHashMap<String, List<String>>()
                def.modelSuggestionsByBrand.forEach { (k, v) ->
                    mergedModels[k] = v.distinctBy { it.trim().lowercase() }
                }
                existing.modelSuggestionsByBrand.forEach { (k, v) ->
                    val filtered = v.filterNot { isSuperseded(k, it) }
                    if (filtered.isNotEmpty()) {
                        val key = mergedModels.keys.firstOrNull { it.equals(k, ignoreCase = true) } ?: k
                        mergedModels[key] = (mergedModels[key].orEmpty() + filtered).distinctBy { it.trim().lowercase() }
                    }
                }
                // Guarantee every merged productDetail model is present and deduplicated in modelSuggestionsByBrand
                mergedDetails.values.forEach { d ->
                    val key = mergedModels.keys.firstOrNull { it.equals(d.brand, ignoreCase = true) } ?: d.brand
                    mergedModels[key] = (mergedModels[key].orEmpty() + d.model).distinctBy { it.trim().lowercase() }
                }

                byId[existing.id] = existing.copy(
                    brands = (existing.brands + def.brands).distinctBy { it.trim().lowercase() },
                    sizeOptions = (existing.sizeOptions + def.sizeOptions).distinctBy { it.trim().lowercase() },
                    spec1Options = (existing.spec1Options + def.spec1Options).distinctBy { it.trim().lowercase() },
                    spec2Options = (existing.spec2Options + def.spec2Options).distinctBy { it.trim().lowercase() },
                    featureTags = (existing.featureTags + def.featureTags).distinctBy { it.trim().lowercase() },
                    conditions = (existing.conditions + def.conditions).distinctBy { it.trim().lowercase() },
                    dummyPhotoPresets = (existing.dummyPhotoPresets + def.dummyPhotoPresets).distinctBy { it.uri },
                    modelSuggestionsByBrand = mergedModels,
                    productDetails = mergedDetails.values.toList()
                )
            }
        }
        val mergedStores = LinkedHashMap<String, GearStorePreset>()
        storePresets.forEach { s -> mergedStores[s.name.lowercase()] = s }
        defaults.storePresets.forEach { s ->
            if (s.name.lowercase() !in mergedStores) mergedStores[s.name.lowercase()] = s
        }
        return copy(
            version = maxOf(version, defaults.version) + 1,
            catalogRevision = maxOf(catalogRevision, defaults.catalogRevision),
            categories = byId.values.sortedBy { it.sortOrder },
            storePresets = mergedStores.values.toList()
        )
    }
}

object GearCatalog {

    const val DEFAULT_TAXONOMY_VERSION = GearBrandProductCatalog.CATALOG_REVISION

    val availableIconKeys: List<Pair<String, String>> = listOf(
        "HELMET" to "Helmet",
        "JACKET" to "Jacket",
        "PANTS" to "Riding Pants",
        "GLOVES" to "Gloves",
        "BOOTS" to "Boots",
        "SHIELD" to "Armour / Guards",
        "LUGGAGE" to "Luggage",
        "RAIN" to "Rain / Base Layers",
        "INTERCOM" to "Intercom",
        "CAMERA" to "Camera / GPS",
        "BAG" to "Backpack / Hydration",
        "TECH" to "Tech / Mounts",
        "STAR" to "Custom Gear"
    )

    val defaultStorePresets: List<GearStorePreset> = listOf(
        GearStorePreset("Rynox Gear Store", "https://www.rynoxgear.com", isOnline = true),
        GearStorePreset("Viaterra Gear", "https://www.viaterragear.com", isOnline = true),
        GearStorePreset("Orion Motors Koramangala", "https://www.orionmotorsindia.com", isOnline = false),
        GearStorePreset("Bikenbiker Indiranagar", "https://www.bikenbiker.com", isOnline = false),
        GearStorePreset("Powersports International", "https://www.powersports.in", isOnline = true),
        GearStorePreset("High Note Performance", "https://www.highnoteperformance.com", isOnline = true),
        GearStorePreset("MotoCentral India", "https://www.motocentral.in", isOnline = true),
        GearStorePreset("Royal Enfield Apparel", "https://store.royalenfield.com", isOnline = true),
        GearStorePreset("RevZilla", "https://www.revzilla.com", isOnline = true),
        GearStorePreset("Amazon India", "https://www.amazon.in", isOnline = true)
    )

    fun normalizeCategoryId(raw: String): String =
        raw.trim()
            .uppercase()
            .replace(Regex("[^A-Z0-9]+"), "_")
            .trim('_')
            .take(40)
            .ifBlank { "CUSTOM_GEAR" }

    private val specsByCategory: Map<GearCategory, GearCategoryFormSpec> = mapOf(
        GearCategory.HELMET to GearCategoryFormSpec(
            category = GearCategory.HELMET,
            id = "HELMET",
            label = "Helmet",
            iconKey = "HELMET",
            sortOrder = 0,
            bannerTitle = "Helmet Safety & Fit Profile",
            bannerSubtitle = "Log ECE/DOT/FIM shell rating, visor setup, and 5-year EPS liner replacement reminder.",
            nameLabel = "Helmet Model *",
            namePlaceholder = "e.g. AGV K6 S / Axor Apex Venomous",
            brands = GearBrandProductCatalog.brandsFrom(GearBrandProductCatalog.helmetProducts),
            sizeLabel = "Shell Size",
            sizeOptions = listOf("XS (53-54 cm)", "S (55-56 cm)", "M (57-58 cm)", "L (59-60 cm)", "XL (61-62 cm)", "XXL (63-64 cm)"),
            spec1Label = "Safety Certification",
            spec1Options = listOf("ECE 22.06", "ECE 22.05", "DOT + ISI", "Snell M2020R", "FIM Racing"),
            spec2Label = "Helmet Style",
            spec2Options = listOf("Full-Face Street", "ADV / Dual-Sport Peak", "Modular Flip-Up", "Track Carbon", "MX Dirt"),
            featureTags = listOf("Pinlock 70/120", "Internal Sun Visor", "Double D-Ring", "Emergency Cheek Pads", "Intercom Ready"),
            conditions = listOf("Brand New", "Like New", "Good", "Visor Replaced", "Due EPS Replacement"),
            expiryLabel = "EPS 5-Year Safety Expiry (YYYY-MM-DD)",
            modelSuggestionsByBrand = GearBrandProductCatalog.modelsMapFrom(GearBrandProductCatalog.helmetProducts),
            productDetails = GearBrandProductCatalog.helmetProducts,
            dummyPhotoPresets = listOf(
                GearPhotoPreset("Carbon Matte Shell", "rc://gear_helmet_carbon"),
                GearPhotoPreset("ADV Dual-Sport Peak", "rc://gear_helmet_adv"),
                GearPhotoPreset("Track Race Visor", "rc://gear_helmet_track")
            )
        ),
        GearCategory.JACKET to GearCategoryFormSpec(
            category = GearCategory.JACKET,
            id = "JACKET",
            label = "Jacket",
            iconKey = "JACKET",
            sortOrder = 1,
            bannerTitle = "Riding Jacket Protection Spec",
            bannerSubtitle = "Capture CE armour rating, airflow mesh vs waterproof layers, and chest fit.",
            nameLabel = "Jacket Model *",
            namePlaceholder = "e.g. Tornado Pro 4 Jacket / Stealth Evo 4 Jacket",
            brands = GearBrandProductCatalog.brandsFrom(GearBrandProductCatalog.jacketProducts),
            sizeLabel = "Chest / Fit Size",
            sizeOptions = listOf("XS (36)", "S (38)", "M (40)", "L (42)", "XL (44)", "XXL (46)", "3XL (48)"),
            spec1Label = "Armour Protection",
            spec1Options = listOf("CE Level 2 (Shoulder/Elbow/Back)", "D3O Level 2 Full", "CE Level 1 + Back Foam", "Knox Urbane AA/AAA"),
            spec2Label = "Weather & Construction",
            spec2Options = listOf("High-Airflow Mesh", "All-Season Touring", "3-Layer Waterproof", "Perforated Leather"),
            featureTags = listOf("Rain Liner", "Thermal Liner", "Chest Protector", "Hydration Bladder Pocket", "Hi-Vis Reflectors"),
            conditions = listOf("Brand New", "Like New", "Good (Washed & Treated)", "Seasoned Touring"),
            modelSuggestionsByBrand = GearBrandProductCatalog.modelsMapFrom(GearBrandProductCatalog.jacketProducts),
            productDetails = GearBrandProductCatalog.jacketProducts,
            dummyPhotoPresets = listOf(
                GearPhotoPreset("Mesh Airflow Kit", "rc://gear_jacket_mesh"),
                GearPhotoPreset("All-Season Touring", "rc://gear_jacket_touring"),
                GearPhotoPreset("Perforated Leather", "rc://gear_jacket_leather")
            )
        ),
        GearCategory.GLOVES to GearCategoryFormSpec(
            category = GearCategory.GLOVES,
            id = "GLOVES",
            label = "Gloves",
            iconKey = "GLOVES",
            sortOrder = 3,
            bannerTitle = "Gloves Grip & Knuckle Spec",
            bannerSubtitle = "Track cuff length, palm sliders, and touchscreen compatibility.",
            nameLabel = "Gloves Model *",
            namePlaceholder = "e.g. Holeshot Pro / GP Pro R3",
            brands = GearBrandProductCatalog.brandsFrom(GearBrandProductCatalog.glovesProducts),
            sizeLabel = "Palm Size",
            sizeOptions = listOf("XS", "S", "M", "L", "XL", "XXL"),
            spec1Label = "Cuff Style",
            spec1Options = listOf("Full Gauntlet Track", "Short Mesh Street", "ADV Mid-Cuff", "Winter Waterproof", "MX Dirt"),
            spec2Label = "Palm & Knuckle Protection",
            spec2Options = listOf("Carbon Knuckle + Knox Scaphoid Slider", "Full-Grain Goatskin + TPU", "Kangaroo Leather Palm", "CE Level 1 KP"),
            featureTags = listOf("Touchscreen Index Tip", "Visor Wiper Blade", "Pinky Bridge", "Perforated Leather", "Waterproof Membrane"),
            conditions = listOf("Brand New", "Like New", "Broken-In", "Track Scuffed"),
            modelSuggestionsByBrand = GearBrandProductCatalog.modelsMapFrom(GearBrandProductCatalog.glovesProducts),
            productDetails = GearBrandProductCatalog.glovesProducts,
            dummyPhotoPresets = listOf(
                GearPhotoPreset("Full Gauntlet Track", "rc://gear_gloves_gauntlet"),
                GearPhotoPreset("Short Mesh Street", "rc://gear_gloves_mesh"),
                GearPhotoPreset("ADV Waterproof", "rc://gear_gloves_adv")
            )
        ),
        GearCategory.BOOTS to GearCategoryFormSpec(
            category = GearCategory.BOOTS,
            id = "BOOTS",
            label = "Boots",
            iconKey = "BOOTS",
            sortOrder = 4,
            bannerTitle = "Riding Boots & Ankle Spec",
            bannerSubtitle = "Configure EU/UK sizing, waterproofing membrane, and buckle/hinge type.",
            nameLabel = "Boots Model *",
            namePlaceholder = "e.g. Adventure Dry High / SMX-6 v3",
            brands = GearBrandProductCatalog.brandsFrom(GearBrandProductCatalog.bootsProducts),
            sizeLabel = "Boot Size (EU / UK)",
            sizeOptions = listOf("EU 39 (UK 5)", "EU 40 (UK 6)", "EU 41 (UK 7)", "EU 42 (UK 8)", "EU 43 (UK 9)", "EU 44 (UK 10)", "EU 45 (UK 11)", "EU 46 (UK 12)"),
            spec1Label = "Boot Category",
            spec1Options = listOf("Tall ADV / Touring", "Track Sport", "Short Urban / Touring", "MX Enduro Hard-Shell"),
            spec2Label = "Closure & Sole",
            spec2Options = listOf("3-Buckle + Velcro", "2-Buckle + Velcro", "4-Buckle + Velcro", "Side Zip + Ratchet", "Lace + Ankle Strap", "BOA Fit System"),
            featureTags = listOf("Gore-Tex / Drytex Waterproof", "Replaceable Toe Slider", "Steel Shank", "TPU Shin Plate", "Vibram Lug Sole"),
            conditions = listOf("Brand New", "Like New", "Broken-In & Waterproof", "Resoled"),
            modelSuggestionsByBrand = GearBrandProductCatalog.modelsMapFrom(GearBrandProductCatalog.bootsProducts),
            productDetails = GearBrandProductCatalog.bootsProducts,
            dummyPhotoPresets = listOf(
                GearPhotoPreset("Tall ADV Waterproof", "rc://gear_boots_adv"),
                GearPhotoPreset("Track Sport Boot", "rc://gear_boots_track"),
                GearPhotoPreset("Urban Riding Shoe", "rc://gear_boots_urban")
            )
        ),
        GearCategory.LUGGAGE to GearCategoryFormSpec(
            category = GearCategory.LUGGAGE,
            id = "LUGGAGE",
            label = "Luggage",
            iconKey = "LUGGAGE",
            sortOrder = 6,
            bannerTitle = "Touring Luggage & Mount Spec",
            bannerSubtitle = "Log litre volume, bike mounting system, and monsoon waterproofing.",
            nameLabel = "Luggage Model *",
            namePlaceholder = "e.g. Claw Mini 48L / Trekker Outback 42L",
            brands = GearBrandProductCatalog.brandsFrom(GearBrandProductCatalog.luggageProducts),
            sizeLabel = "Capacity (Litres)",
            sizeOptions = listOf("6L–8L Tank Bag", "13L–15L Tank Bag", "22L–28L Tailpack", "35L–40L Drybag", "42L–45L Top Box", "48L–50L Tailbag", "60L–64L Saddlebags", "70L+ Overland"),
            spec1Label = "Luggage Form",
            spec1Options = listOf("Tailbag / Rackless", "Saddlebags Pair", "Magnetic / Strap Tank Bag", "Aluminium Top Box", "Hard Panniers", "Hydration Backpack"),
            spec2Label = "Mounting System",
            spec2Options = listOf("Quick-Release Straps", "Magnetic Tank Mount", "Tanklock Flange", "Monokey Plate", "MOLLE Webbing"),
            featureTags = listOf("100% Waterproof Dryliner", "Rain Cover Included", "Quick-Access Hydration", "Lockable Latches", "Heat Shield Pad"),
            conditions = listOf("Brand New", "Like New", "Good (All Buckles Intact)", "Trail Patina"),
            modelSuggestionsByBrand = GearBrandProductCatalog.modelsMapFrom(GearBrandProductCatalog.luggageProducts),
            productDetails = GearBrandProductCatalog.luggageProducts,
            dummyPhotoPresets = listOf(
                GearPhotoPreset("48L Tailbag Rig", "rc://gear_luggage_tailbag"),
                GearPhotoPreset("Magnetic Tankbag", "rc://gear_luggage_tankbag"),
                GearPhotoPreset("Overland Panniers", "rc://gear_luggage_panniers")
            )
        ),
        GearCategory.INTERCOM to GearCategoryFormSpec(
            category = GearCategory.INTERCOM,
            id = "INTERCOM",
            label = "Intercom",
            iconKey = "INTERCOM",
            sortOrder = 8,
            bannerTitle = "Helmet Intercom & Comms Spec",
            bannerSubtitle = "Track mesh protocol, group range, and audio speaker package.",
            nameLabel = "Intercom Model *",
            namePlaceholder = "e.g. Packtalk Edge / 50S Harman Kardon",
            brands = GearBrandProductCatalog.brandsFrom(GearBrandProductCatalog.intercomProducts),
            sizeLabel = "Audio & Mount Kit",
            sizeOptions = listOf("Harman Kardon HD + Clamp", "JBL 40mm/45mm + Magnetic", "Slim Helmet Mount", "Universal Dual Boom/Wire", "Magnetic Dock Kit"),
            spec1Label = "Comms Protocol",
            spec1Options = listOf("DMC Dynamic Mesh Gen 2", "Mesh 3.0 + Wave Intercom", "Mesh 2.0 + Bluetooth 5", "RideGrid + Bluetooth", "Mesh + Bluetooth 5", "Bluetooth 5.2 Live Intercom", "Bluetooth 5.1 Intercom"),
            spec2Label = "Group Size & Range",
            spec2Options = listOf("Solo / Nav Audio", "2 Riders • 600m", "2 Riders • 800m", "4 Riders • 1.2 km", "8–15 Riders • 1.6 km", "Open Mesh • 2+ km"),
            featureTags = listOf("Firmware Updated", "Music Sharing", "Voice Assistant", "USB-C Fast Charge", "IP67 Waterproof"),
            conditions = listOf("Brand New", "Mint Battery", "Good (Daily Commute)", "Spare Clamp Kit"),
            expiryLabel = "Warranty Expiry (optional, YYYY-MM-DD)",
            modelSuggestionsByBrand = GearBrandProductCatalog.modelsMapFrom(GearBrandProductCatalog.intercomProducts),
            productDetails = GearBrandProductCatalog.intercomProducts,
            dummyPhotoPresets = listOf(
                GearPhotoPreset("Mesh Helmet Unit", "rc://gear_intercom_mesh"),
                GearPhotoPreset("HD Speaker & Clamp", "rc://gear_intercom_speakers"),
                GearPhotoPreset("Slim Comm Pod", "rc://gear_intercom_pod")
            )
        ),
        GearCategory.CAMERA to GearCategoryFormSpec(
            category = GearCategory.CAMERA,
            id = "CAMERA",
            label = "Camera & GPS",
            iconKey = "CAMERA",
            sortOrder = 9,
            bannerTitle = "Action Cam, CarPlay & Moto GPS Rig",
            bannerSubtitle = "Log recording resolution, moto navigation screen, mount setup, and SD/battery loadout.",
            nameLabel = "Camera / GPS Model *",
            namePlaceholder = "e.g. Hero 13 Black / X4 8K / zumo XT2",
            brands = GearBrandProductCatalog.brandsFrom(GearBrandProductCatalog.cameraProducts),
            sizeLabel = "Storage / Mounting Kit",
            sizeOptions = listOf("128GB + 2 Batteries", "256GB + 3 Enduro", "512GB + ND Filters", "1TB Dual-Card Rig", "Hardwired 12V Moto Dock"),
            spec1Label = "Video / Display Spec",
            spec1Options = listOf(
                "5.3K 60fps • HyperSmooth",
                "8K / 5.7K 360° FlowState",
                "8K / 4K 120fps • FlowState",
                "4K 120fps • RockSteady",
                "4K 30fps • EIS",
                "Dedicated Moto GPS • 6\" Ultra-Bright",
                "5\" CarPlay / Android Auto + Dual Dashcam",
                "6.25\" CarPlay / Android Auto + TPMS",
                "Minimalist Turn-by-Turn GPS",
                "Satellite SOS & Tracker"
            ),
            spec2Label = "Primary Mount Position",
            spec2Options = listOf("Helmet Chin Mount", "Helmet Side Mount", "Handlebar RAM Clamp", "Selfie Stick Tail 360°", "Windshield / Suction Tank"),
            featureTags = listOf("External Helmet Mic", "Media Mod / Mic Adapter", "Waterproof Case", "GPS Telemetry Overlay", "ND Filter Set"),
            conditions = listOf("Brand New", "Mint", "Good (Lens Protector On)", "Trail Scuffed Case"),
            expiryLabel = "Warranty / Care Plan Expiry (optional, YYYY-MM-DD)",
            modelSuggestionsByBrand = GearBrandProductCatalog.modelsMapFrom(GearBrandProductCatalog.cameraProducts),
            productDetails = GearBrandProductCatalog.cameraProducts,
            dummyPhotoPresets = listOf(
                GearPhotoPreset("Helmet Chin Mount", "rc://gear_camera_chin"),
                GearPhotoPreset("360° Tail Rig", "rc://gear_camera_360"),
                GearPhotoPreset("Handlebar Telemetry", "rc://gear_camera_bar")
            )
        )
    )

    private val extendedDefaultSpecs: List<GearCategoryFormSpec> = listOf(
        GearCategoryFormSpec(
            category = GearCategory.JACKET,
            id = "RIDING_PANTS",
            label = "Riding Pants",
            iconKey = "PANTS",
            sortOrder = 2,
            bannerTitle = "Riding Pants & Kevlar Denim Spec",
            bannerSubtitle = "Track CE abrasion rating, knee/hip armour level, and waist/inseam fit.",
            nameLabel = "Pants / Jeans Model *",
            namePlaceholder = "e.g. Airtex Riding Pants / Stealth Evo 4 Pants / Austin Riding Jeans",
            brands = GearBrandProductCatalog.brandsFrom(GearBrandProductCatalog.ridingPantsProducts),
            sizeLabel = "Waist Size",
            sizeOptions = listOf("28 (XS)", "30 (S)", "32 (M)", "34 (L)", "36 (XL)", "38 (XXL)", "40 (3XL)"),
            spec1Label = "Abrasion & Armour Rating",
            spec1Options = listOf(
                "CE Class AA • Level 2 Knee/Hip",
                "CE Class AAA • Aramid/Leather",
                "CE Class AA • Level 1 Knee/Hip",
                "CE Class AA • D3O Level 1/2",
                "CE Class AA • D3O Level 2",
                "CE Class A • Level 2 Knee/Hip",
                "CE Class A • Level 1 Knee",
                "Off-Road / ADV Shell"
            ),
            spec2Label = "Construction & Fit",
            spec2Options = listOf("High-Airflow Mesh", "All-Season Touring", "3-Layer Waterproof", "Kevlar Riding Denim", "Armoured Base Layer"),
            featureTags = listOf("Waterproof Rain Liner", "Thermal Liner", "Full-Length Side Zip", "Stretch Accordion Panels", "Jacket Connection Zip", "Hi-Vis Reflectors"),
            conditions = listOf("Brand New", "Like New", "Good (Washed & Treated)", "Seasoned Touring"),
            modelSuggestionsByBrand = GearBrandProductCatalog.modelsMapFrom(GearBrandProductCatalog.ridingPantsProducts),
            productDetails = GearBrandProductCatalog.ridingPantsProducts,
            dummyPhotoPresets = listOf(
                GearPhotoPreset("Mesh Touring Pants", "rc://gear_jacket_mesh"),
                GearPhotoPreset("All-Season ADV Pants", "rc://gear_jacket_touring")
            )
        ),
        GearCategoryFormSpec(
            category = GearCategory.JACKET,
            id = "ARMOUR",
            label = "Body Armour",
            iconKey = "SHIELD",
            sortOrder = 5,
            bannerTitle = "Body Armour, Braces & Airbags",
            bannerSubtitle = "Log knee braces, airbag vests, CE Level 2 back/chest inserts, and armoured base shirts.",
            nameLabel = "Armour / Guard Model *",
            namePlaceholder = "e.g. Dual Axis Knee / Tech-Air 5 / Bastion Bionic",
            brands = GearBrandProductCatalog.brandsFrom(GearBrandProductCatalog.armourProducts),
            sizeLabel = "Fit Size",
            sizeOptions = listOf("S/M", "L/XL", "XXL", "Universal Adjustable"),
            spec1Label = "Impact Certification",
            spec1Options = listOf(
                "Electronic Autonomous Airbag",
                "Medical-Grade Knee Brace",
                "CE Level 2 Full Upper",
                "CE Level 2 Knee/Shin",
                "CE Level 2 Back",
                "CE Level 2 Chest",
                "CE Level 1 / 2 Pivoting",
                "CE Level 1 Knee",
                "CE Certified Neck Brace"
            ),
            spec2Label = "Protection Zone",
            spec2Options = listOf("Knee & Shin Guards", "Airbag Vest", "Back & Chest Protector", "Armoured Base Shirt", "Armoured Shorts", "Neck Brace"),
            featureTags = listOf("Articulated Hinge", "Hyper-Extension Stop", "Autonomous Sensors", "Bluetooth App Sync", "CE Level 2 Back", "CE Level 2 Chest", "Breathable 3D Mesh", "Adjustable Straps"),
            conditions = listOf("Brand New", "Like New", "Good (Straps Intact)", "Post-Impact Inspect"),
            expiryLabel = "Airbag Service / Inspection Due (optional, YYYY-MM-DD)",
            modelSuggestionsByBrand = GearBrandProductCatalog.modelsMapFrom(GearBrandProductCatalog.armourProducts),
            productDetails = GearBrandProductCatalog.armourProducts,
            dummyPhotoPresets = listOf(
                GearPhotoPreset("Armour & Protectors", "rc://gear_jacket_touring"),
                GearPhotoPreset("Mesh Impact Shirt", "rc://gear_jacket_mesh")
            )
        ),
        GearCategoryFormSpec(
            category = GearCategory.JACKET,
            id = "RAIN_BASE_LAYER",
            label = "Rain & Base Layers",
            iconKey = "RAIN",
            sortOrder = 7,
            bannerTitle = "Rain Gear & Technical Base Layers",
            bannerSubtitle = "Track hydrostatic waterproof rating, cooling/thermal base layers, and balaclavas.",
            nameLabel = "Rain / Layer Model *",
            namePlaceholder = "e.g. H2Go Pro 4 Rain Jacket / Vapour Pro Base Layer / Hurricane v2",
            brands = GearBrandProductCatalog.brandsFrom(GearBrandProductCatalog.rainBaseLayerProducts),
            sizeLabel = "Size",
            sizeOptions = listOf("XS", "S", "M", "L", "XL", "XXL", "3XL", "Free Size"),
            spec1Label = "Weather Rating",
            spec1Options = listOf("28,000mm Gore-Tex", "15,000mm Waterproof", "10,000mm Waterproof", "5,000mm Waterproof", "Moisture-Wicking Cooling", "Sub-Zero Thermal"),
            spec2Label = "Layer Type",
            spec2Options = listOf("2-Piece Rain Suit", "1-Piece Rain Suit", "Summer Base Layer", "Winter Base Layer", "Balaclava / Neck Tube", "Rain Accessories"),
            featureTags = listOf("100% Seam-Sealed", "Hi-Vis Neon Panels", "Packs Into Pouch", "Over-Gear Cut", "Quick-Dry Anti-Odor", "Windproof Chest Panel", "4-Way Stretch"),
            conditions = listOf("Brand New", "Like New", "Waterproof Re-Treated", "Backup Kit"),
            modelSuggestionsByBrand = GearBrandProductCatalog.modelsMapFrom(GearBrandProductCatalog.rainBaseLayerProducts),
            productDetails = GearBrandProductCatalog.rainBaseLayerProducts,
            dummyPhotoPresets = listOf(
                GearPhotoPreset("Monsoon Over-Suit", "rc://gear_jacket_touring"),
                GearPhotoPreset("Cooling Base Kit", "rc://gear_jacket_mesh")
            )
        )
    )

    val allDefaultSpecs: List<GearCategoryFormSpec>
        get() = (GearCategory.entries.map { specsByCategory.getValue(it) } + extendedDefaultSpecs)
            .sortedBy { it.sortOrder }

    fun defaultTaxonomy(): GearTaxonomyCatalog = GearTaxonomyCatalog(
        id = "gear_taxonomy",
        title = "Riding Gear Master Taxonomy",
        version = DEFAULT_TAXONOMY_VERSION,
        catalogRevision = DEFAULT_TAXONOMY_VERSION,
        categories = allDefaultSpecs,
        storePresets = defaultStorePresets,
        isSyncedFromCloud = false
    )

    fun specFor(category: GearCategory): GearCategoryFormSpec =
        specsByCategory.getValue(category)

    fun brandsFor(category: GearCategory): List<String> =
        specFor(category).brands

    fun modelSuggestionsFor(category: GearCategory, brand: String): List<String> =
        specFor(category).modelSuggestionsByBrand[brand].orEmpty()

    fun photoPresetsFor(category: GearCategory): List<GearPhotoPreset> =
        specFor(category).dummyPhotoPresets
}
