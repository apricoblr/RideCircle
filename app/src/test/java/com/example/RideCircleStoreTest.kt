package com.example

import com.example.data.*
import com.example.store.RideCircleStore
import com.example.ui.theme.RideCircleThemePreset
import org.junit.Assert.*
import org.junit.Test

class RideCircleStoreTest {

    @Test
    fun `resolveQrPayload decodes rider group and vehicle URIs`() {
        val store = RideCircleStore()

        val riderRes = store.resolveQrPayload("ridecircle://rider/u1")
        assertTrue(riderRes is QrScanResult.RiderQr)
        assertEquals("Arjun Menon", (riderRes as QrScanResult.RiderQr).rider.name)

        val groupRes = store.resolveQrPayload("ridecircle://group/g1")
        assertTrue(groupRes is QrScanResult.GroupQr)
        assertEquals("g1", (groupRes as QrScanResult.GroupQr).group.id)

        val clubLinkRes = store.resolveQrPayload("https://ridecircle.in/join/g2")
        assertTrue(clubLinkRes is QrScanResult.GroupQr)
        assertEquals("g2", (clubLinkRes as QrScanResult.GroupQr).group.id)

        val vehicleRes = store.resolveQrPayload("ridecircle://vehicle/v1")
        assertTrue(vehicleRes is QrScanResult.VehicleQr)
        assertEquals("v1", (vehicleRes as QrScanResult.VehicleQr).vehicle.id)
        assertNotNull(vehicleRes.owner)

        val communityVehicleRes = store.resolveQrPayload("ridecircle://vehicle/v4")
        assertTrue(communityVehicleRes is QrScanResult.VehicleQr)
        assertEquals("Vikram Rathore", (communityVehicleRes as QrScanResult.VehicleQr).owner?.name)

        val rideRes = store.resolveQrPayload("ridecircle://ride/r1")
        assertTrue(rideRes is QrScanResult.RideQr)

        val eventRes = store.resolveQrPayload("ridecircle://event/e3")
        assertTrue(eventRes is QrScanResult.EventQr)

        // Pre-populated linked front-page posts from MockData
        assertTrue(store.uiState.value.posts.any { it.linkedRoute == "vehicle_detail/v4" })
        assertTrue(store.uiState.value.posts.any { it.linkedRoute == "gear_post_detail/p0_gear" })
    }

    @Test
    fun `adding vehicle gear group or ride auto posts to front page`() {
        val store = RideCircleStore()
        val initialCount = store.uiState.value.posts.size

        store.saveVehicle(
            editingId = null,
            name = "Apex 450",
            make = "Royal Enfield",
            model = "Himalayan 450",
            year = 2025,
            type = VehicleType.BIKE,
            regNo = "KA-01-XY-9999",
            odometerKm = 120,
            specs = "452cc Sherpa",
            modsText = "Barkbusters",
            serviceDueDate = "2027-01-01",
            nextServiceKm = 5000,
            insuranceExpiry = "2027-06-01",
            pucExpiry = "2027-03-01"
        )
        assertEquals(initialCount + 1, store.uiState.value.posts.size)
        assertTrue(store.uiState.value.posts.first().caption.contains("Apex 450"))
        assertTrue(store.uiState.value.posts.first().linkedRoute?.startsWith("vehicle_detail/") == true)

        store.saveGearItem(
            editingId = null,
            category = GearCategory.HELMET,
            name = "Apex Carbon",
            brand = "Arai",
            size = "L",
            purchaseDate = "2026-01-01",
            expiryDate = "2031-01-01",
            condition = "Mint"
        )
        assertEquals(initialCount + 2, store.uiState.value.posts.size)
        assertTrue(store.uiState.value.posts.first().caption.contains("Apex Carbon"))
        assertTrue(store.uiState.value.posts.first().linkedRoute?.startsWith("gear_post_detail/") == true)

        store.saveGroup(
            editingGroupId = null,
            name = "Coorg Trailblazers",
            city = "Madikeri",
            type = GroupType.MIXED,
            privacy = GroupPrivacy.PUBLIC,
            description = "Estate trails and coffee runs",
            rulesText = "Wear gear"
        )
        assertEquals(initialCount + 3, store.uiState.value.posts.size)
        assertTrue(store.uiState.value.posts.first().caption.contains("Coorg Trailblazers"))
        assertTrue(store.uiState.value.posts.first().linkedRoute?.startsWith("group_detail/") == true)
    }

    @Test
    fun `vehicle catalog filters makes models and years by bike or bicycle`() {
        val bikeMakes = VehicleCatalog.makesFor(VehicleType.BIKE)
        val bicycleMakes = VehicleCatalog.makesFor(VehicleType.BICYCLE)
        assertTrue("Royal Enfield" in bikeMakes)
        assertTrue("KTM" in bikeMakes)
        assertFalse("Trek" in bikeMakes)
        assertTrue("Trek" in bicycleMakes)
        assertTrue("Specialized" in bicycleMakes)
        assertFalse("Royal Enfield" in bicycleMakes)

        val re2024Models = VehicleCatalog.modelsFor(VehicleType.BIKE, "Royal Enfield", 2024).map { it.model }
        assertTrue("Himalayan 450" in re2024Models)

        val re2015Models = VehicleCatalog.modelsFor(VehicleType.BIKE, "Royal Enfield", 2015).map { it.model }
        assertFalse("Himalayan 450" in re2015Models)
        assertTrue("Classic 350" in re2015Models)

        val h450Years = VehicleCatalog.yearsFor(VehicleType.BIKE, "Royal Enfield", "Himalayan 450")
        assertTrue(2024 in h450Years)
        assertFalse(2020 in h450Years)

        val trekModels = VehicleCatalog.modelsFor(VehicleType.BICYCLE, "Trek", 2024).map { it.model }
        assertTrue("Checkpoint SL 6 AXS" in trekModels)
        assertTrue("Fuel EX 8 XT" in trekModels)
    }

    @Test
    fun `all mock media URIs resolve to bundled domain assets and themed avatars`() {
        val allUrls = buildList {
            MockData.groups.forEach { add(it.coverImage to it.name) }
            MockData.rides.forEach { r ->
                add(r.coverImage to r.title)
                r.albumPhotos.forEach { add(it to r.title) }
            }
            MockData.events.forEach { add(it.coverImage to it.title) }
            MockData.travelogues.forEach { t ->
                add(t.coverImage to t.title)
                t.days.forEach { add(it.photoUrl to it.title) }
            }
            MockData.feedPosts.forEach { add(it.imageUrl to it.caption) }
            MockData.vehicles.forEach { v -> v.photos.forEach { add(it to v.model) } }
            MockData.gearItems.forEach { g ->
                assertTrue("Expected multiple photos for ${g.name}", g.galleryPhotos.size >= 2)
                g.galleryPhotos.forEach { add(it to g.name) }
            }
            MockData.marketplaceListings.forEach { m -> m.photos.forEach { add(it to m.title) } }
            MockData.garages.forEach { add(it.photoUrl to it.name) }
        }
        assertTrue(allUrls.isNotEmpty())
        allUrls.forEach { (url, desc) ->
            assertTrue("Expected local rc:// URI for $desc, got $url", url.startsWith("rc://"))
            val spec = com.example.ui.components.DummyMediaResolver.resolvePhoto(url, desc)
            assertTrue("Expected valid drawable res for $url", spec.drawableRes != 0)
        }
        MockData.riders.forEach { rider ->
            assertTrue(rider.avatarUrl.startsWith("rc://"))
            assertNotNull(
                "Expected avatar spec for ${rider.name}",
                com.example.ui.components.DummyMediaResolver.resolveAvatar(rider.avatarUrl, rider.avatarInitials)
            )
        }
    }

    @Test
    fun `gear catalog provides category-specific brands specs and saves specsSummary`() {
        val helmetSpec = GearCatalog.specFor(GearCategory.HELMET)
        val intercomSpec = GearCatalog.specFor(GearCategory.INTERCOM)
        val luggageSpec = GearCatalog.specFor(GearCategory.LUGGAGE)

        assertTrue("AGV" in helmetSpec.brands)
        assertFalse("GoPro" in helmetSpec.brands)
        assertNotNull(helmetSpec.expiryLabel)

        assertTrue("Sena" in intercomSpec.brands)
        assertTrue("Cardo" in intercomSpec.brands)
        assertTrue(luggageSpec.expiryLabel == null)
        assertEquals("Capacity (Litres)", luggageSpec.sizeLabel)

        val store = RideCircleStore()
        store.saveGearItem(
            editingId = null,
            category = GearCategory.INTERCOM,
            name = "Packtalk Edge",
            brand = "Cardo",
            size = "JBL 40mm/45mm + Magnetic",
            purchaseDate = "2026-11-14",
            expiryDate = null,
            condition = "Brand New",
            specsSummary = "DMC Dynamic Mesh Gen 2 • 8–15 Riders • 1.6 km"
        )
        val saved = store.uiState.value.gear.first()
        assertEquals("Cardo", saved.brand)
        assertTrue(saved.specsSummary.contains("DMC Dynamic Mesh"))
        assertTrue(store.uiState.value.posts.first().caption.contains("DMC Dynamic Mesh"))
    }

    @Test
    fun `club merch supports buying franchise items claiming freebies and admin drops`() {
        val store = RideCircleStore()

        // Every club has merch items and all photo URIs resolve locally
        MockData.groups.forEach { g ->
            val clubItems = store.uiState.value.merchByGroup(g.id)
            assertTrue("Expected merch for ${g.name}", clubItems.isNotEmpty())
        }
        MockData.clubMerch.forEach { m ->
            assertTrue(m.photoUrl.startsWith("rc://"))
            val spec = com.example.ui.components.DummyMediaResolver.resolvePhoto(m.photoUrl, m.name)
            assertTrue(spec.drawableRes != 0)
        }

        // Buy paid item (2x tee at ₹799 = ₹1598)
        val initialPosts = store.uiState.value.posts.size
        val teeBefore = store.uiState.value.clubMerch.first { it.id == "cm_bb_tee" }
        store.buyOrClaimMerch("cm_bb_tee", "L", 2, "Pickup at Next Bangalore Bullets Meet")
        val teeAfter = store.uiState.value.clubMerch.first { it.id == "cm_bb_tee" }
        assertEquals(teeBefore.stockLeft - 2, teeAfter.stockLeft)
        assertEquals(2, teeAfter.myOrderCount)
        assertEquals(1598, store.uiState.value.merchOrders.first().totalInr)
        assertEquals(initialPosts + 1, store.uiState.value.posts.size)

        // Claim freebie keychain (₹0) and ensure duplicate claim is blocked
        val keyBefore = store.uiState.value.clubMerch.first { it.id == "cm_bb_key" }
        store.buyOrClaimMerch("cm_bb_key", "One Size", 1, "Pickup at Next Bangalore Bullets Meet")
        val keyAfter = store.uiState.value.clubMerch.first { it.id == "cm_bb_key" }
        assertTrue(keyAfter.claimedByMe)
        assertEquals(keyBefore.stockLeft - 1, keyAfter.stockLeft)
        assertEquals(0, store.uiState.value.merchOrders.first().totalInr)

        // Second claim attempt shouldn't reduce stock further
        store.buyOrClaimMerch("cm_bb_key", "One Size", 1, "Pickup at Next Bangalore Bullets Meet")
        assertEquals(keyBefore.stockLeft - 1, store.uiState.value.clubMerch.first { it.id == "cm_bb_key" }.stockLeft)

        // Admin drops a new giveaway hat
        val merchCountBefore = store.uiState.value.clubMerch.size
        store.createClubMerch(
            groupId = "g1",
            name = "10th Anniversary Club Cap",
            category = MerchCategory.CAP,
            availability = MerchAvailability.GIVEAWAY,
            priceInr = 0,
            sizesText = "Free Size",
            stockLeft = 10,
            description = "Limited edition cap",
            eligibilityNote = "Anniversary ride giveaway"
        )
        assertEquals(merchCountBefore + 1, store.uiState.value.clubMerch.size)
        assertEquals(0, store.uiState.value.clubMerch.first().priceInr)
    }

    @Test
    fun `default theme is daylight trail and gear supports multiple dummy or user photos with edit lookup`() {
        val store = RideCircleStore()
        assertEquals(RideCircleThemePreset.DAYLIGHT_TRAIL, store.uiState.value.settings.themePreset)
        assertFalse(store.uiState.value.settings.themePreset.isDark)

        // All 7 gear categories have dummy photo presets and resolve locally
        GearCategory.entries.forEach { cat ->
            val presets = GearCatalog.photoPresetsFor(cat)
            assertTrue("Expected dummy photo presets for $cat", presets.size >= 2)
            presets.forEach { preset ->
                assertTrue(preset.uri.startsWith("rc://"))
                val resolved = com.example.ui.components.DummyMediaResolver.resolvePhoto(preset.uri, preset.label)
                assertTrue(resolved.drawableRes != 0)
            }
        }

        // Save gear with multiple photos (custom gallery URI + dummy pic)
        val initialGearCount = store.uiState.value.gear.size
        store.saveGearItem(
            editingId = null,
            category = GearCategory.HELMET,
            name = "Hornet X2 Matte",
            brand = "Shoei",
            size = "L (59-60 cm)",
            purchaseDate = "2026-11-16",
            expiryDate = "2031-11-16",
            condition = "Brand New",
            specsSummary = "ECE 22.06 • ADV / Dual-Sport Peak",
            photos = listOf("content://media/picker/0/101", "rc://gear_helmet_adv")
        )
        assertEquals(initialGearCount + 1, store.uiState.value.gear.size)
        val added = store.uiState.value.gear.first()
        assertEquals(listOf("content://media/picker/0/101", "rc://gear_helmet_adv"), added.galleryPhotos)
        assertEquals("content://media/picker/0/101", added.photoUrl)
        assertEquals(added, store.uiState.value.gearById(added.id))

        // Edit existing gear item photos and condition
        store.saveGearItem(
            editingId = added.id,
            category = GearCategory.HELMET,
            name = "Hornet X2 Matte",
            brand = "Shoei",
            size = "L (59-60 cm)",
            purchaseDate = "2026-11-16",
            expiryDate = "2031-11-16",
            condition = "Like New",
            specsSummary = "ECE 22.06 • ADV / Dual-Sport Peak • Pinlock 70/120",
            photos = listOf("rc://gear_helmet_adv", "rc://gear_helmet_carbon", "content://media/picker/0/101")
        )
        val edited = store.uiState.value.gearById(added.id)!!
        assertEquals("Like New", edited.condition)
        assertEquals(3, edited.galleryPhotos.size)
        assertEquals("rc://gear_helmet_adv", edited.photoUrl)
    }

    @Test
    fun `accessory catalog covers all categories subcategories brands products and updates vehicle mods`() {
        // Every AccessoryCategory has spec, subcategories, brands, and products
        AccessoryCategory.entries.forEach { cat ->
            val spec = AccessoryCatalog.specFor(cat)
            assertTrue("Expected subcategories for $cat", spec.subCategories.isNotEmpty())
            spec.subCategories.forEach { sub ->
                assertTrue("Expected brands for ${cat.label} -> ${sub.name}", sub.brands.isNotEmpty())
                sub.brands.forEach { br ->
                    val products = sub.productsByBrand[br].orEmpty()
                    assertTrue("Expected products for ${sub.name} -> $br", products.isNotEmpty())
                }
            }
        }

        // Every accessory category has dummy photo presets that resolve locally
        AccessoryCategory.entries.forEach { cat ->
            val presets = AccessoryCatalog.photoPresetsFor(cat)
            assertTrue("Expected dummy photo presets for $cat", presets.size >= 3)
            presets.forEach { preset ->
                assertTrue(preset.uri.startsWith("rc://"))
                val resolved = com.example.ui.components.DummyMediaResolver.resolvePhoto(preset.uri, preset.label)
                assertTrue(resolved.drawableRes != 0)
            }
        }

        // Mock vehicle accessories have valid local mock photos
        MockData.vehicles.forEach { veh ->
            veh.accessories.forEach { acc ->
                assertTrue("Expected photos for ${acc.displayTitle}", acc.photos.isNotEmpty())
                acc.galleryPhotos.forEach { uri ->
                    val resolved = com.example.ui.components.DummyMediaResolver.resolvePhoto(uri, acc.displayTitle)
                    assertTrue(resolved.drawableRes != 0)
                }
            }
        }

        // Motorcycle vs Bicycle filtering works properly
        val bikeArmorSubs = AccessoryCatalog.subCategoriesFor(AccessoryCategory.PROTECTION_ARMOR, VehicleType.BIKE).map { it.name }
        val bicycleArmorSubs = AccessoryCatalog.subCategoriesFor(AccessoryCategory.PROTECTION_ARMOR, VehicleType.BICYCLE).map { it.name }
        assertTrue("Crash Guards & Engine Bars" in bikeArmorSubs)
        assertFalse("Bicycle Frame Guards & Mudguards" in bikeArmorSubs)
        assertTrue("Bicycle Frame Guards & Mudguards" in bicycleArmorSubs)
        assertFalse("Crash Guards & Engine Bars" in bicycleArmorSubs)
        assertFalse(AccessoryCategory.EXHAUST_PERFORMANCE in AccessoryCatalog.categoriesFor(VehicleType.BICYCLE))

        val store = RideCircleStore()
        val initialPosts = store.uiState.value.posts.size
        val v1Before = store.uiState.value.vehicleById("v1")!!
        val beforeAccCount = v1Before.effectiveAccessories.size

        // Add accessory with custom gallery URI + mock pic (posts to Home feed)
        store.addVehicleAccessory(
            vehicleId = "v1",
            category = AccessoryCategory.LIGHTING_ELECTRICAL,
            subCategory = "Auxiliary Pods & Fog Lamps",
            brand = "Denali Electronics",
            productName = "D4 2.0 Hybrid Aux Pods",
            notes = "Crash-bar mounted with DataDim",
            priceInr = 38000,
            installedDate = "2026-11-16",
            postToFeed = true,
            photos = listOf("content://media/picker/0/202", "rc://acc_aux_pods")
        )
        val v1AfterAdd = store.uiState.value.vehicleById("v1")!!
        assertEquals(beforeAccCount + 1, v1AfterAdd.effectiveAccessories.size)
        val addedAcc = v1AfterAdd.effectiveAccessories.first()
        assertEquals("Denali Electronics D4 2.0 Hybrid Aux Pods", addedAcc.displayTitle)
        assertEquals(listOf("content://media/picker/0/202", "rc://acc_aux_pods"), addedAcc.galleryPhotos)
        assertEquals(addedAcc, store.uiState.value.accessoryById("v1", addedAcc.id))
        assertTrue("Denali Electronics D4 2.0 Hybrid Aux Pods" in v1AfterAdd.mods)
        assertEquals(initialPosts + 1, store.uiState.value.posts.size)
        assertTrue(store.uiState.value.posts.first().caption.contains("D4 2.0 Hybrid Aux Pods"))

        // Edit existing accessory details & photos via saveVehicleAccessory
        store.saveVehicleAccessory(
            vehicleId = "v1",
            editingAccessoryId = addedAcc.id,
            category = AccessoryCategory.LIGHTING_ELECTRICAL,
            subCategory = "Auxiliary Pods & Fog Lamps",
            brand = "Denali Electronics",
            productName = "D7 TriOptic LED Light Pods",
            notes = "Upgraded to D7 pods with amber snap lenses",
            priceInr = 54500,
            installedDate = "2026-11-16",
            photos = listOf("rc://acc_aux_pods", "rc://acc_led_headlight", "content://media/picker/0/202"),
            postToFeed = false
        )
        val editedAcc = store.uiState.value.accessoryById("v1", addedAcc.id)!!
        assertEquals("Denali Electronics D7 TriOptic LED Light Pods", editedAcc.displayTitle)
        assertEquals(54500, editedAcc.priceInr)
        assertEquals(3, editedAcc.galleryPhotos.size)
        assertTrue("Denali Electronics D7 TriOptic LED Light Pods" in store.uiState.value.vehicleById("v1")!!.mods)

        // Remove accessory and confirm sync with mods
        store.removeVehicleAccessory("v1", addedAcc.id)
        val v1AfterRemove = store.uiState.value.vehicleById("v1")!!
        assertEquals(beforeAccCount, v1AfterRemove.effectiveAccessories.size)
        assertNull(store.uiState.value.accessoryById("v1", addedAcc.id))
        assertFalse("Denali Electronics D7 TriOptic LED Light Pods" in v1AfterRemove.mods)

        // Save new bicycle with structured accessories
        val pickedAcc = VehicleAccessory(
            id = "acc_test_1",
            category = AccessoryCategory.NAVIGATION_MOUNT,
            subCategory = "GPS Cycling Computers & Power Meters",
            brand = "Garmin",
            productName = "Edge 840 Solar GPS Computer",
            priceInr = 54990,
            photos = listOf("rc://acc_cyclocomp")
        )
        store.saveVehicle(
            editingId = null,
            name = "Gravel Explorer",
            make = "Giant",
            model = "Revolt Advanced 2",
            year = 2025,
            type = VehicleType.BICYCLE,
            regNo = "GNT-REV-4444",
            odometerKm = 350,
            specs = "Advanced Composite Carbon • Shimano GRX 2x12",
            modsText = pickedAcc.displayTitle,
            serviceDueDate = "2027-02-01",
            nextServiceKm = 2500,
            insuranceExpiry = "2027-08-01",
            pucExpiry = "",
            accessories = listOf(pickedAcc)
        )
        val newVeh = store.uiState.value.vehicles.first()
        assertEquals("Gravel Explorer", newVeh.name)
        assertEquals(VehicleType.BICYCLE, newVeh.type)
        assertEquals(listOf(pickedAcc), newVeh.accessories)
        assertEquals(listOf("Garmin Edge 840 Solar GPS Computer"), newVeh.mods)
    }

    @Test
    fun accessoriesVault_aggregatesAcrossCurrentUserVehicles() {
        val store = RideCircleStore()
        val initialMyVehicles = store.uiState.value.vehicles.filter { it.ownerId == store.uiState.value.currentUserId }
        val initialAccs = initialMyVehicles.flatMap { it.effectiveAccessories }
        val initialSpend = initialAccs.sumOf { it.priceInr }
        assertTrue(initialMyVehicles.isNotEmpty())
        assertTrue(initialAccs.isNotEmpty())

        val targetVehicle = initialMyVehicles.first()
        store.addVehicleAccessory(
            vehicleId = targetVehicle.id,
            category = AccessoryCategory.EXHAUST_PERFORMANCE,
            subCategory = "Slip-On Exhausts",
            brand = "Akrapovic",
            productName = "Titanium Slip-On Line",
            notes = "Vault test install",
            priceInr = 45000,
            installedDate = "2026-11-16",
            postToFeed = false,
            photos = listOf("rc://acc_exhaust_slipon")
        )

        val updatedMyVehicles = store.uiState.value.vehicles.filter { it.ownerId == store.uiState.value.currentUserId }
        val updatedAccs = updatedMyVehicles.flatMap { it.effectiveAccessories }
        assertEquals(initialAccs.size + 1, updatedAccs.size)
        assertEquals(initialSpend + 45000, updatedAccs.sumOf { it.priceInr })
    }

    @Test
    fun supportDeveloper_buildsValidUpiUriAndValidatesAmounts() {
        assertEquals("100", com.example.ui.screens.SupportDeveloperConfig.formatAmountForUpi(100, false, ""))
        assertEquals("250", com.example.ui.screens.SupportDeveloperConfig.formatAmountForUpi(null, true, "250"))
        assertEquals("99.50", com.example.ui.screens.SupportDeveloperConfig.formatAmountForUpi(null, true, "99.5"))
        assertNull(com.example.ui.screens.SupportDeveloperConfig.formatAmountForUpi(null, false, ""))
        assertNull(com.example.ui.screens.SupportDeveloperConfig.formatAmountForUpi(null, true, "0"))
        assertNull(com.example.ui.screens.SupportDeveloperConfig.formatAmountForUpi(null, true, "abc"))

        val uriString = com.example.ui.screens.SupportDeveloperConfig.buildUpiUriString("250")
        val uri = java.net.URI(uriString)
        assertEquals("upi", uri.scheme)
        assertEquals("pay", uri.host)
        assertTrue(uriString.contains("pa=${com.example.ui.screens.SupportDeveloperConfig.UPI_ID}"))
        assertTrue(uriString.contains("pn=${com.example.ui.screens.SupportDeveloperConfig.PAYEE_NAME}"))
        assertTrue(uriString.contains("am=250"))
        assertTrue(uriString.contains("cu=INR"))
        assertTrue(uriString.contains("tn=Bike%20Club%20App%20Support"))
    }

    @Test
    fun removeGearItem_removesGearFromVaultAndReminders() {
        val store = RideCircleStore()
        store.saveGearItem(
            editingId = null,
            category = GearCategory.HELMET,
            name = "Temp Carbon Lid",
            brand = "AGV",
            size = "M",
            purchaseDate = "2022-01-01",
            expiryDate = "2026-11-25",
            condition = "Good",
            specsSummary = "ECE 22.06"
        )
        val created = store.uiState.value.gear.first()
        assertEquals("Temp Carbon Lid", created.name)
        assertTrue(store.uiState.value.reminderBanners.any { it.id == "rem_gear_${created.id}" })

        store.removeGearItem(created.id)
        assertNull(store.uiState.value.gearById(created.id))
        assertFalse(store.uiState.value.reminderBanners.any { it.id == "rem_gear_${created.id}" })
    }

    @Test
    fun storeWebsite_showroomUsedVehicle_and_serviceCenterDetails_persistAndValidateMockData() {
        val store = RideCircleStore()

        // 1. MockData populated with store/website, showroom details, used vehicle history, and service centre details
        assertTrue(MockData.gearItems.all { it.storeName.isNotBlank() && it.storeWebsite.isNotBlank() })
        val allMockAccs = MockData.vehicles.flatMap { it.accessories }
        assertTrue(allMockAccs.all { it.storeName.isNotBlank() && it.storeWebsite.isNotBlank() })
        assertTrue(MockData.vehicles.all { it.showroomName.isNotBlank() && it.showroomCity.isNotBlank() })
        assertTrue(MockData.vehicles.any { it.isUsedVehicle && it.previousOwnersCount >= 1 && it.purchaseOdometerKm > 0 })
        val allMockLogs = MockData.vehicles.flatMap { it.serviceLogs }
        assertTrue(allMockLogs.isNotEmpty())
        assertTrue(allMockLogs.all { it.serviceCenterCity.isNotBlank() && it.serviceCenterPhone.isNotBlank() })

        // 2. Save Gear with store & website
        store.saveGearItem(
            editingId = null,
            category = GearCategory.JACKET,
            name = "Tornado Pro V4",
            brand = "Rynox",
            size = "L",
            purchaseDate = "2026-11-16",
            expiryDate = null,
            condition = "Brand New",
            specsSummary = "CE Level 2 Mesh",
            photos = listOf("rc://gear_jacket_mesh"),
            storeName = "Rynox Online Flagship",
            storeWebsite = "https://www.rynoxgear.com",
            isOnlinePurchase = true
        )
        val addedGear = store.uiState.value.gear.first()
        assertEquals("Rynox Online Flagship", addedGear.storeName)
        assertEquals("https://www.rynoxgear.com", addedGear.storeWebsite)
        assertTrue(addedGear.isOnlinePurchase)

        // 3. Save Accessory with store & website
        store.addVehicleAccessory(
            vehicleId = "v1",
            category = AccessoryCategory.LUGGAGE_RACKS,
            subCategory = "Pannier Racks & Top Plates",
            brand = "Zana",
            productName = "Himalayan Pannier Frame",
            notes = "Quick lock",
            priceInr = 7999,
            installedDate = "2026-11-16",
            postToFeed = false,
            photos = listOf("rc://acc_pannier_rack"),
            storeName = "Zana Motorcycles",
            storeWebsite = "https://www.zanamotorcycles.com",
            isOnlinePurchase = true
        )
        val addedAcc = store.uiState.value.vehicleById("v1")!!.effectiveAccessories.first()
        assertEquals("Zana Motorcycles", addedAcc.storeName)
        assertEquals("https://www.zanamotorcycles.com", addedAcc.storeWebsite)
        assertTrue(addedAcc.isOnlinePurchase)

        // 4. Add a Vehicle with Showroom details, then update it as a Used/Pre-Owned vehicle
        store.saveVehicle(
            editingId = null,
            name = "Scrambler 400X",
            make = "Triumph",
            model = "Scrambler 400 X",
            year = 2025,
            type = VehicleType.BIKE,
            regNo = "KA-01-TR-4001",
            odometerKm = 150,
            specs = "398cc Single",
            modsText = "",
            serviceDueDate = "2027-03-01",
            nextServiceKm = 5000,
            insuranceExpiry = "2027-06-01",
            pucExpiry = "2027-06-01",
            isUsedVehicle = false,
            showroomName = "Keerthi Triumph",
            showroomCity = "Bengaluru",
            showroomPhone = "+91 80 4903 7777",
            showroomAddress = "Residency Road, Shanthala Nagar",
            purchaseDate = "2025-09-10",
            purchasePriceInr = 325000
        )
        val createdVeh = store.uiState.value.vehicles.first()
        assertFalse(createdVeh.isUsedVehicle)
        assertEquals("Keerthi Triumph", createdVeh.showroomName)
        assertEquals("Bengaluru", createdVeh.showroomCity)

        store.saveVehicle(
            editingId = createdVeh.id,
            name = "Scrambler 400X",
            make = "Triumph",
            model = "Scrambler 400 X",
            year = 2025,
            type = VehicleType.BIKE,
            regNo = "KA-01-TR-4001",
            odometerKm = 4800,
            specs = "398cc Single",
            modsText = "",
            serviceDueDate = "2027-03-01",
            nextServiceKm = 10000,
            insuranceExpiry = "2027-06-01",
            pucExpiry = "2027-06-01",
            accessories = createdVeh.effectiveAccessories,
            isUsedVehicle = true,
            showroomName = "Keerthi Triumph",
            showroomCity = "Bengaluru",
            showroomPhone = "+91 80 4903 7777",
            showroomAddress = "Residency Road, Shanthala Nagar",
            purchaseDate = "2026-10-02",
            purchasePriceInr = 258000,
            previousOwnersCount = 1,
            previousOwnerName = "Rohan Das",
            purchaseOdometerKm = 3200,
            acquisitionNotes = "First service verified at Keerthi Triumph"
        )
        val updatedVeh = store.uiState.value.vehicleById(createdVeh.id)!!
        assertTrue(updatedVeh.isUsedVehicle)
        assertEquals(1, updatedVeh.previousOwnersCount)
        assertEquals("Rohan Das", updatedVeh.previousOwnerName)
        assertEquals(3200, updatedVeh.purchaseOdometerKm)
        assertEquals(258000, updatedVeh.purchasePriceInr)

        // 5. Add Service Log with complete Service Centre details
        store.addServiceLog(
            vehicleId = createdVeh.id,
            title = "Annual 5k Service",
            workshop = "Keerthi Triumph Service",
            odo = 5120,
            costInr = 4650,
            notes = "Synthetic oil, filter & chain slack adjustment",
            serviceCenterCity = "Bengaluru",
            serviceCenterPhone = "+91 80 4903 7788",
            serviceCenterAddress = "Koramangala 3rd Block",
            serviceType = "Authorized Service"
        )
        val logged = store.uiState.value.vehicleById(createdVeh.id)!!.serviceLogs.first()
        assertEquals("Keerthi Triumph Service", logged.workshop)
        assertEquals("Bengaluru", logged.serviceCenterCity)
        assertEquals("+91 80 4903 7788", logged.serviceCenterPhone)
        assertEquals("Koramangala 3rd Block", logged.serviceCenterAddress)
        assertEquals("Authorized Service", logged.serviceType)
    }

    @Test
    fun partnerBusinessHub_catalogs_and_verifiedReviews_workEndToEnd() {
        val store = RideCircleStore()
        val initialState = store.uiState.value

        // 1. MockData verification across Store, Showroom, and Mechanic businesses + local assets
        assertTrue(initialState.businessesOwnedBy(initialState.currentUserId).isNotEmpty())
        assertTrue(initialState.garages.any { PartnerRole.STORE in it.effectiveRoles && it.products.isNotEmpty() })
        assertTrue(initialState.garages.any { PartnerRole.SHOWROOM in it.effectiveRoles && it.showroomUnits.isNotEmpty() })
        assertTrue(initialState.garages.any { PartnerRole.MECHANIC in it.effectiveRoles && it.serviceMenu.isNotEmpty() })
        assertTrue(initialState.partnerInquiries.isNotEmpty())
        MockData.garages.forEach { g ->
            assertTrue(com.example.ui.components.DummyMediaResolver.resolvePhoto(g.photoUrl, g.name).drawableRes != 0)
            g.products.forEach { p ->
                p.galleryPhotos.forEach { uri ->
                    assertTrue(com.example.ui.components.DummyMediaResolver.resolvePhoto(uri, p.displayTitle).drawableRes != 0)
                }
            }
            g.showroomUnits.forEach { u ->
                u.galleryPhotos.forEach { uri ->
                    assertTrue(com.example.ui.components.DummyMediaResolver.resolvePhoto(uri, u.displayName).drawableRes != 0)
                }
            }
        }

        // 2. Register a hybrid Store + Showroom + Mechanic business
        val postsBefore = store.uiState.value.posts.size
        val createdId = store.savePartnerBusiness(
            editingId = null,
            name = "Apex Moto Vault & Garage",
            roles = listOf(PartnerRole.STORE, PartnerRole.SHOWROOM, PartnerRole.MECHANIC),
            primaryType = GarageType.GEAR_STORE,
            tagline = "Helmets, Certified Used Bikes & Master Bay",
            city = "Bengaluru",
            address = "MG Road, Bengaluru",
            phone = "+91 80 4100 9900",
            websiteUrl = "apexmotovault.in",
            hours = "10:00 AM – 8:00 PM",
            brandsText = "Shoei, Triumph, Royal Enfield",
            servicesText = "Helmet Fitting, Dyno Tune",
            isOnlineStore = true,
            testRidesAvailable = true,
            financeAvailable = true,
            photoUrl = null
        )
        val created = store.uiState.value.garageById(createdId)!!
        assertEquals(initialState.currentUserId, created.ownerUserId)
        assertEquals("https://apexmotovault.in", created.websiteUrl)
        assertEquals(3, created.effectiveRoles.size)
        assertEquals(postsBefore + 1, store.uiState.value.posts.size)

        // 3. Add category-wise products & toggle stock
        store.savePartnerProduct(
            partnerId = createdId,
            editingProductId = null,
            domain = ProductDomain.RIDING_GEAR,
            categoryName = GearCategory.HELMET.label,
            subCategory = "ADV Peak",
            brand = "Shoei",
            productName = "Hornet X2 Adventure",
            priceInr = 56000,
            mrpInr = 59000,
            stockStatus = StockStatus.IN_STOCK,
            compatibleVehicleTypes = listOf(VehicleType.BIKE),
            compatibleMakesText = "Royal Enfield, Triumph",
            specsSummary = "AIM+ shell, V-460 peak",
            isOnlineAvailable = true,
            isInStoreAvailable = true,
            photoUrl = null
        )
        val addedProd = store.uiState.value.garageById(createdId)!!.products.first()
        assertEquals(GearCategory.HELMET.label, addedProd.categoryName)
        assertTrue(GearCategory.HELMET.label in store.uiState.value.garageById(createdId)!!.productCategories)
        store.updatePartnerProductStock(createdId, addedProd.id, StockStatus.LOW_STOCK)
        assertEquals(StockStatus.LOW_STOCK, store.uiState.value.garageById(createdId)!!.products.first().stockStatus)

        // 4. Add showroom new & used vehicle unit and toggle Sold/Available
        store.saveShowroomUnit(
            partnerId = createdId,
            editingUnitId = null,
            vehicleType = VehicleType.BIKE,
            make = "Triumph",
            model = "Tiger 900 GT Pro",
            variant = "Snowdonia White",
            year = 2024,
            isUsed = true,
            priceInr = 1245000,
            odometerKm = 6200,
            previousOwnersCount = 1,
            testRideAvailable = true,
            availabilityLabel = "Certified Pre-Owned",
            specsSummary = "Full service book",
            highlights = "Includes top box",
            photoUrl = null
        )
        val addedUnit = store.uiState.value.garageById(createdId)!!.showroomUnits.first()
        assertTrue(addedUnit.isUsed)
        store.toggleShowroomUnitAvailability(createdId, addedUnit.id)
        assertEquals("Sold", store.uiState.value.garageById(createdId)!!.showroomUnits.first().availabilityLabel)

        // 5. Add categorized service menu item
        store.savePartnerService(
            partnerId = createdId,
            editingServiceId = null,
            category = ServicePackageCategory.SUSPENSION_BRAKES,
            title = "Fork Oil & Preload Calibration",
            description = "Maxima fork fluid & rider sag dial-in",
            priceFromInr = 3200,
            priceToInr = 4500,
            estimatedDuration = "3 hrs",
            warrantyNote = "6-month seal warranty",
            supportedTypes = listOf(VehicleType.BIKE)
        )
        assertEquals(1, store.uiState.value.garageById(createdId)!!.serviceMenu.size)

        // 6. Claim an unowned storefront (Bikenbiker) and verify ownership updates
        assertNull(store.uiState.value.garageById("ga_store_bikenbiker")!!.ownerUserId)
        store.claimPartnerBusiness("ga_store_bikenbiker")
        assertEquals(initialState.currentUserId, store.uiState.value.garageById("ga_store_bikenbiker")!!.ownerUserId)

        // 7. Verified Customer badge + single-review upsert + helpful upvote + owner reply
        val highlander = store.uiState.value.garageById("ga1")!!
        // u1 has service log sl2 at "Highlander Moto Works" -> auto Verified Customer
        assertTrue(store.uiState.value.isVerifiedCustomerOf("u1", highlander))

        val countBeforeReview = highlander.reviewCount
        store.submitPartnerReview(
            partnerId = "ga1",
            overallRating = 5,
            subRatings = mapOf(
                RatingDimension.QUALITY_WORKMANSHIP to 5,
                RatingDimension.PRICING_TRANSPARENCY to 4,
                RatingDimension.TIMELINESS_SUPPORT to 5
            ),
            purchasedOrServicedTag = "5,000 km Periodic Check",
            comment = "Chain & oil check completed cleanly.",
            photos = listOf("rc://rev_service_proof")
        )
        val afterFirstReview = store.uiState.value.garageById("ga1")!!
        assertEquals(countBeforeReview + 1, afterFirstReview.reviewCount)
        val u1Review = afterFirstReview.reviews.first { it.userId == "u1" }
        assertTrue(u1Review.isVerifiedCustomer)

        // Re-submitting as u1 updates the existing review rather than duplicating count
        store.submitPartnerReview(
            partnerId = "ga1",
            overallRating = 4,
            subRatings = mapOf(
                RatingDimension.QUALITY_WORKMANSHIP to 5,
                RatingDimension.PRICING_TRANSPARENCY to 4,
                RatingDimension.TIMELINESS_SUPPORT to 4
            ),
            purchasedOrServicedTag = "5,000 km Periodic Check",
            comment = "Updated: great workmanship and fair pricing.",
            photos = listOf("rc://rev_service_proof")
        )
        val afterUpdateReview = store.uiState.value.garageById("ga1")!!
        assertEquals(countBeforeReview + 1, afterUpdateReview.reviewCount)
        assertEquals(1, afterUpdateReview.reviews.count { it.userId == "u1" })

        // Helpful toggle & Owner Reply (u1 owns ga1)
        store.toggleHelpfulPartnerReview("ga1", u1Review.id)
        assertTrue("u1" in store.uiState.value.garageById("ga1")!!.reviews.first { it.id == u1Review.id }.helpfulVoterIds)
        store.replyToPartnerReview("ga1", u1Review.id, "Thank you for riding with Highlander!")
        assertEquals(
            "Thank you for riding with Highlander!",
            store.uiState.value.garageById("ga1")!!.reviews.first { it.id == u1Review.id }.ownerReply?.text
        )

        // 8. Submit Quote Inquiry & update status
        val inquiriesBefore = store.uiState.value.partnerInquiries.size
        store.submitPartnerInquiry(
            partnerId = createdId,
            vehicleId = "v1",
            inquiryType = "Service Estimate",
            selectedItems = listOf("Fork Oil & Preload Calibration"),
            preferredDate = "Sun, 29 Nov 2026",
            notes = "Setting sag with loaded panniers"
        )
        assertEquals(inquiriesBefore + 1, store.uiState.value.partnerInquiries.size)
        val newInq = store.uiState.value.partnerInquiries.first()
        store.updateInquiryStatus(newInq.id, "Confirmed")
        assertEquals("Confirmed", store.uiState.value.partnerInquiries.first { it.id == newInq.id }.status)
    }

    @Test
    fun storeDirectory_stateCity_and_categorySubCategoryFilters_workCorrectly() {
        val store = RideCircleStore()
        val garages = store.uiState.value.garages

        // All mock garages resolve a non-blank effectiveState and explicit state across 11 Indian states
        assertTrue(garages.all { it.state.isNotBlank() && it.effectiveState == it.state })
        val states = garages.map { it.effectiveState }.distinct().sorted()
        assertEquals(
            listOf(
                "Chandigarh",
                "Delhi NCR",
                "Goa",
                "Gujarat",
                "Karnataka",
                "Kerala",
                "Maharashtra",
                "Rajasthan",
                "Tamil Nadu",
                "Telangana",
                "West Bengal"
            ),
            states
        )

        // City fallback infers state cleanly when state field is blank
        val kochiFallback = GaragePlace(
            id = "temp_kl",
            name = "Malabar Moto Works",
            type = GarageType.SERVICE_CENTER,
            city = "Kochi",
            address = "NH66 Edappally",
            phone = "+91 484 222 1100",
            brands = listOf("Royal Enfield"),
            services = listOf("Periodic Service"),
            hours = "9 AM - 7 PM",
            isOpenNow = true,
            rating = 4.7f,
            reviewCount = 0,
            distanceKm = 5f,
            photoUrl = "rc://gar_highlander",
            reviews = emptyList()
        )
        assertEquals("Kerala", kochiFallback.effectiveState)

        // Category & Sub-Category extraction + matching on Orion Motors (Riding Gear store)
        val orion = store.uiState.value.garageById("ga_store_orion")!!
        assertTrue(GearCategory.HELMET.label in orion.allCategories)
        assertTrue("Full-Face Carbon / Street" in orion.subCategoriesFor(GearCategory.HELMET.label))
        assertTrue(orion.matchesCategoryAndSubCategory(GearCategory.HELMET.label, "Full-Face Carbon / Street"))
        assertFalse(orion.matchesCategoryAndSubCategory(GearCategory.HELMET.label, "Dynamic Mesh Intercom"))

        // Service package category & duration/type matching on Highlander
        val highlander = store.uiState.value.garageById("ga1")!!
        assertTrue(ServicePackageCategory.SUSPENSION_BRAKES.label in highlander.allCategories)
        assertTrue(highlander.matchesCategoryAndSubCategory(ServicePackageCategory.SUSPENSION_BRAKES.label, "USD Fork Oil, Seal & Sag Setup"))

        // Saving partner business with explicit state persists properly
        val kochiPartnerId = store.savePartnerBusiness(
            editingId = null,
            name = "Travancore Riders Hub",
            roles = listOf(PartnerRole.STORE, PartnerRole.SHOWROOM),
            primaryType = GarageType.SHOWROOM,
            tagline = "Touring gear & pre-owned ADV showcase",
            city = "Kochi",
            address = "Edappally Bypass, Kochi",
            phone = "+91 484 400 1234",
            websiteUrl = "travancoreriders.in",
            hours = "10:00 AM – 8:00 PM",
            brandsText = "Royal Enfield, Rynox",
            servicesText = "Test Rides",
            isOnlineStore = true,
            testRidesAvailable = true,
            financeAvailable = true,
            photoUrl = null,
            state = "Kerala"
        )
        val savedPartner = store.uiState.value.garageById(kochiPartnerId)!!
        assertEquals("Kochi", savedPartner.city)
        assertEquals("Kerala", savedPartner.state)
        assertEquals("Kerala", savedPartner.effectiveState)
    }

    @Test
    fun mockData_contains100Riders_100Posts_and_expandedPartnersWithValidRefs() {
        val store = RideCircleStore()
        val state = store.uiState.value

        // 100 distinct riders
        assertEquals(100, MockData.riders.size)
        assertEquals(100, state.riders.size)
        assertEquals(100, state.riders.map { it.id }.distinct().size)
        assertEquals(100, state.leaderboard.size)

        // 100 distinct feed posts with valid rider authors & comment authors
        assertEquals(100, MockData.feedPosts.size)
        assertEquals(100, state.posts.size)
        assertEquals(100, state.posts.map { it.id }.distinct().size)
        val riderIds = state.riders.map { it.id }.toSet()
        state.posts.forEach { post ->
            assertTrue("Missing author ${post.userId} for post ${post.id}", post.userId in riderIds)
            post.comments.forEach { c ->
                assertTrue("Missing comment author ${c.userId}", c.userId in riderIds)
            }
        }

        // Base sample stores, showrooms, service centres & breakdown rescue partners (37 RE showrooms live in Firestore only)
        assertEquals(30, MockData.garages.size)
        assertEquals(30, state.garages.map { it.id }.distinct().size)
        assertTrue(state.garages.count { PartnerRole.STORE in it.effectiveRoles } >= 14)
        assertTrue(state.garages.count { PartnerRole.SHOWROOM in it.effectiveRoles } >= 8)
        assertTrue(state.garages.count { PartnerRole.MECHANIC in it.effectiveRoles } >= 19)
        assertTrue(state.garages.count { PartnerRole.TOWING in it.effectiveRoles } >= 4)
        assertTrue(state.partnerInquiries.size >= 8)

        // Review counts and reviewer IDs remain consistent
        state.garages.forEach { g ->
            assertEquals("Review count mismatch on ${g.name}", g.reviews.size, g.reviewCount)
            g.reviews.forEach { rev ->
                assertTrue("Missing reviewer ${rev.userId} on ${g.name}", rev.userId in riderIds)
            }
        }

        // Verify Bicycle pivot: Vehicles, Groups, Marketplace, and Stores support Bicycles cleanly
        assertTrue(VehicleType.entries == listOf(VehicleType.BIKE, VehicleType.BICYCLE))
        assertTrue(ListingCategory.BICYCLES in ListingCategory.entries)
        assertEquals("Bicycles", ListingCategory.BICYCLES.label)
        assertTrue(state.vehicles.any { it.type == VehicleType.BICYCLE })
        assertTrue(state.groups.any { it.type == GroupType.BICYCLE })
        assertTrue(state.listings.any { it.category == ListingCategory.BICYCLES })
        assertTrue(state.garages.any { PartnerRole.STORE in it.effectiveRoles && it.products.any { p -> VehicleType.BICYCLE in p.compatibleVehicleTypes } })
        assertTrue(state.garages.any { PartnerRole.SHOWROOM in it.effectiveRoles && it.showroomUnits.any { u -> u.vehicleType == VehicleType.BICYCLE } })
        assertTrue(state.garages.any { PartnerRole.MECHANIC in it.effectiveRoles && it.serviceMenu.any { s -> VehicleType.BICYCLE in s.supportedTypes } })
    }

    @Test
    fun `localization resolves all 5 supported languages and managed media URIs persist across store actions`() {
        assertEquals("en", com.example.ui.i18n.AppLocalization.localeTagFor("English (India)"))
        assertEquals("kn", com.example.ui.i18n.AppLocalization.localeTagFor("Kannada"))
        assertEquals("hi", com.example.ui.i18n.AppLocalization.localeTagFor("Hindi"))
        assertEquals("mr", com.example.ui.i18n.AppLocalization.localeTagFor("Marathi"))
        assertEquals("ta", com.example.ui.i18n.AppLocalization.localeTagFor("Tamil"))
        assertEquals("en", com.example.ui.i18n.AppLocalization.localeTagFor("Unknown"))

        val managedUri = "rcmedia://media_test_001"
        assertTrue(com.example.firebase.MediaStorageManager.isManagedMediaUri(managedUri))
        assertEquals("media_test_001", com.example.firebase.MediaStorageManager.extractMediaId(managedUri))
        assertFalse(com.example.firebase.MediaStorageManager.isManagedMediaUri("rc://post/post_dawn_twisties"))

        val store = RideCircleStore()
        store.createPost(
            caption = "Uploaded sunrise shot from Nandi!",
            location = "Nandi Hills",
            groupId = "g1",
            imageSeed = managedUri
        )
        assertEquals(managedUri, store.uiState.value.posts.first().imageUrl)

        store.saveVehicle(
            editingId = null,
            name = "Cloud Touring 450",
            make = "Royal Enfield",
            model = "Himalayan 450",
            year = 2025,
            type = VehicleType.BIKE,
            regNo = "KA-03-RC-2026",
            odometerKm = 320,
            specs = "452cc Sherpa",
            modsText = "Crash Guard",
            serviceDueDate = "2027-01-15",
            nextServiceKm = 5000,
            insuranceExpiry = "2027-06-15",
            pucExpiry = "2027-03-15",
            photos = listOf(managedUri)
        )
        assertTrue(managedUri in store.uiState.value.vehicles.first().photos)

        store.addPhotoToRideAlbum("r1", managedUri)
        assertEquals(managedUri, store.uiState.value.rideById("r1")?.albumPhotos?.first())

        store.resetOnboardingForReplay()
        assertFalse(store.uiState.value.hasCompletedOnboarding)
    }

    @Test
    fun `onboarding filters primary styles and suggested circles by machine type and search query`() {
        val motoStyles = com.example.ui.screens.OnboardingCatalog.stylesForMachineType(
            com.example.ui.screens.OnboardingCatalog.MACHINE_MOTORCYCLES
        )
        val cycleStyles = com.example.ui.screens.OnboardingCatalog.stylesForMachineType(
            com.example.ui.screens.OnboardingCatalog.MACHINE_BICYCLES
        )
        assertTrue(motoStyles.any { it.contains("ADV") })
        assertFalse(motoStyles.any { it.contains("Peloton") })
        assertTrue(cycleStyles.any { it.contains("Gravel") })
        assertTrue(cycleStyles.any { it.contains("MTB") })
        assertFalse(cycleStyles.any { it.contains("Cruiser") })

        val motoGroups = com.example.ui.screens.OnboardingCatalog.filterGroups(
            MockData.groups,
            com.example.ui.screens.OnboardingCatalog.MACHINE_MOTORCYCLES
        )
        assertTrue(motoGroups.isNotEmpty())
        assertTrue(motoGroups.none { it.type == GroupType.BICYCLE })

        val cycleGroups = com.example.ui.screens.OnboardingCatalog.filterGroups(
            MockData.groups,
            com.example.ui.screens.OnboardingCatalog.MACHINE_BICYCLES
        )
        assertTrue(cycleGroups.isNotEmpty())
        assertTrue(cycleGroups.none { it.type == GroupType.BIKE })

        val bothGroups = com.example.ui.screens.OnboardingCatalog.filterGroups(
            MockData.groups,
            com.example.ui.screens.OnboardingCatalog.MACHINE_BOTH
        )
        assertEquals(MockData.groups.size, bothGroups.size)

        val searched = com.example.ui.screens.OnboardingCatalog.filterGroups(
            MockData.groups,
            com.example.ui.screens.OnboardingCatalog.MACHINE_BICYCLES,
            query = "Konkan"
        )
        assertEquals(1, searched.size)
        assertEquals("Konkan Peloton & Roadies", searched.first().name)

        // Location-aware sorting: Pune user sees Pune circle first, then Mumbai (nearest), before Chandigarh
        val puneRanked = com.example.ui.screens.OnboardingCatalog.filterGroups(
            MockData.groups,
            com.example.ui.screens.OnboardingCatalog.MACHINE_BOTH,
            userCity = "Pune"
        )
        assertEquals("Pune", puneRanked.first().city)
        assertEquals("Mumbai", puneRanked[1].city)
        assertEquals("Chandigarh", puneRanked.last().city)

        // Alias normalization: "Bangalore" matches "Bengaluru" circles first
        val blrRanked = com.example.ui.screens.OnboardingCatalog.filterGroups(
            MockData.groups,
            com.example.ui.screens.OnboardingCatalog.MACHINE_BOTH,
            userCity = "Bangalore"
        )
        assertEquals("Bengaluru", blrRanked[0].city)
        assertEquals("Bengaluru", blrRanked[1].city)

        // Nearby city with no exact group (Hyderabad) ranks closest South/West cities ahead of Chandigarh
        val hydRanked = com.example.ui.screens.OnboardingCatalog.filterGroups(
            MockData.groups,
            com.example.ui.screens.OnboardingCatalog.MACHINE_BOTH,
            userCity = "Hyderabad"
        )
        assertTrue(hydRanked.first().city in setOf("Bengaluru", "Pune", "Chennai"))
        assertEquals("Chandigarh", hydRanked.last().city)

        // Search ignores user's city and finds circles across all cities
        val searchFromChennai = com.example.ui.screens.OnboardingCatalog.filterGroups(
            MockData.groups,
            com.example.ui.screens.OnboardingCatalog.MACHINE_BICYCLES,
            query = "Himalayan",
            userCity = "Chennai"
        )
        assertEquals(1, searchFromChennai.size)
        assertEquals("Himalayan Riders India", searchFromChennai.first().name)

        // Detected onboarding city updates rider profile city
        val store = RideCircleStore()
        store.completeOnboarding("Highway Touring", setOf("g3"), detectedCity = "Pune")
        assertEquals("Pune", store.uiState.value.currentUser.city)
    }

    @Test
    fun `admin backend contract enforces super admin email and rule-aligned shared payloads`() {
        // Super Admin email check is case-insensitive and strict
        assertTrue(com.example.firebase.AdminBackendContract.isSuperAdminEmail("APRICO.blr@gmail.com"))
        assertTrue(com.example.firebase.AdminBackendContract.isSuperAdminEmail("  aprico.blr@gmail.com  "))
        assertFalse(com.example.firebase.AdminBackendContract.isSuperAdminEmail("aprico@gmail.com"))
        assertFalse(com.example.firebase.AdminBackendContract.isSuperAdminEmail(null))

        // Doc ID sanitization complies with ^[a-zA-Z0-9_\-]+$
        val safeId = com.example.firebase.AdminBackendContract.sanitizeDocId("grp/my club #1!")
        assertTrue(safeId.matches(Regex("^[a-zA-Z0-9_\\-]+$")))

        // Regular rider submissions default to PENDING moderationStatus and non-privileged flags
        val sampleGroup = MockData.groups.first()
        val riderGroupPayload = com.example.firebase.SharedCommunityMappers.sharedGroupToMap(
            uid = "rider_123",
            group = sampleGroup,
            isSuperAdmin = false
        )
        assertEquals("PENDING", riderGroupPayload["moderationStatus"])
        assertEquals(false, riderGroupPayload["isFeatured"])
        assertEquals("rider_123", riderGroupPayload["createdBy"])

        // Super Admin submissions auto-approve
        val superGroupPayload = com.example.firebase.SharedCommunityMappers.sharedGroupToMap(
            uid = "super_uid",
            group = sampleGroup,
            isSuperAdmin = true
        )
        assertEquals("APPROVED", superGroupPayload["moderationStatus"])

        // Partner submission sets isVerifiedPartner = false for regular riders
        val partnerPayload = com.example.firebase.SharedCommunityMappers.sharedPartnerToMap(
            uid = "rider_123",
            partner = MockData.garages.first(),
            isSuperAdmin = false
        )
        assertEquals("PENDING", partnerPayload["moderationStatus"])
        assertEquals(false, partnerPayload["isVerifiedPartner"])

        // Listing maps ACTIVE -> AVAILABLE to match firestore.rules enum
        val listingPayload = com.example.firebase.SharedCommunityMappers.sharedListingToMap(
            uid = "rider_123",
            listing = MockData.marketplaceListings.first().copy(status = ListingStatus.ACTIVE),
            isSuperAdmin = false
        )
        assertEquals("AVAILABLE", listingPayload["status"])
        assertEquals("PENDING", listingPayload["moderationStatus"])

        // Moderation report starts OPEN and normalizes targetType
        val reportPayload = com.example.firebase.SharedCommunityMappers.moderationReportToMap(
            reportId = "rep_1",
            reporterId = "rider_123",
            targetType = "user",
            targetId = "u2",
            reason = "Spam"
        )
        assertEquals("USER", reportPayload["targetType"])
        assertEquals("OPEN", reportPayload["status"])

        // Dismissing admin announcement hides it cleanly in UI state
        val store = RideCircleStore()
        store.dismissAnnouncement("ann_1")
        assertTrue("ann_1" in store.uiState.value.dismissedAnnouncementIds)
    }

    @Test
    fun `social links normalize handles block unsafe schemes and persist across riders groups events and partners`() {
        // Normalization of handles, WhatsApp numbers, domains
        assertEquals(
            "https://instagram.com/arjun.rides",
            SocialLinkUtils.normalizeUrl(SocialPlatform.INSTAGRAM, "@arjun.rides")
        )
        assertEquals(
            "https://wa.me/919845011223",
            SocialLinkUtils.normalizeUrl(SocialPlatform.WHATSAPP, "98450 11223")
        )
        assertEquals(
            "https://youtube.com/@ridetours",
            SocialLinkUtils.normalizeUrl(SocialPlatform.YOUTUBE, "@ridetours")
        )
        assertEquals(
            "https://www.strava.com/athletes/arjun",
            SocialLinkUtils.normalizeUrl(SocialPlatform.STRAVA, "arjun")
        )
        assertEquals(
            "https://www.rynoxgear.com",
            SocialLinkUtils.normalizeUrl(SocialPlatform.WEBSITE, "www.rynoxgear.com")
        )

        // Dangerous schemes MUST be rejected
        assertNull(SocialLinkUtils.normalizeUrl(SocialPlatform.WEBSITE, "javascript:alert(1)"))
        assertNull(SocialLinkUtils.normalizeUrl(SocialPlatform.INSTAGRAM, "file:///etc/passwd"))
        assertNull(SocialLinkUtils.normalizeUrl(SocialPlatform.YOUTUBE, "data:text/html,<script>x</script>"))
        assertNull(SocialLinkUtils.normalizeUrl(SocialPlatform.WHATSAPP, "intent://scan/#Intent;end"))

        // Map sanitization filters unknown keys and unsafe values
        val sanitized = SocialLinkUtils.sanitizeLinksMap(
            mapOf(
                "instagram" to "@valid.rider",
                "website" to "javascript:alert(1)",
                "malicious_key" to "https://evil.com"
            )
        )
        assertEquals(mapOf("instagram" to "https://instagram.com/valid.rider"), sanitized)

        // Store updates across rider profile, privacy toggle, group, event, and partner business
        val store = RideCircleStore()
        store.updateMySocialLinks(
            mapOf(
                "instagram" to "@arjun.updated",
                "whatsapp" to "+91 98450 99887"
            )
        )
        assertEquals("https://instagram.com/arjun.updated", store.uiState.value.currentUser.socialLinks["instagram"])
        assertEquals("https://wa.me/919845099887", store.uiState.value.currentUser.socialLinks["whatsapp"])

        store.updateSettings { it.copy(showSocialLinks = false) }
        assertFalse(store.uiState.value.settings.showSocialLinks)
        assertFalse(store.uiState.value.currentUser.showSocialLinks)

        store.saveGroup(
            editingGroupId = null,
            name = "Malnad ADV Club",
            city = "Chikmagalur",
            type = GroupType.BIKE,
            privacy = GroupPrivacy.PUBLIC,
            description = "Ghat trail club",
            rulesText = "Full gear",
            socialLinks = mapOf("instagram" to "@malnad.adv", "telegram" to "malnadadv")
        )
        val createdGroup = store.uiState.value.groups.first()
        assertEquals("https://instagram.com/malnad.adv", createdGroup.socialLinks["instagram"])
        assertEquals("https://t.me/malnadadv", createdGroup.socialLinks["telegram"])

        store.createEvent(
            title = "Ghat Dawn Run",
            type = EventType.MEET,
            venue = "Nandi Base",
            city = "Bengaluru",
            dateLabel = "Sun, 27 Dec 2026",
            feeInr = 0,
            capacity = 80,
            description = "Breakfast meet",
            socialLinks = mapOf("instagram" to "@ghatdawnrun", "website" to "ghatdawn.in")
        )
        val createdEvent = store.uiState.value.events.first()
        assertEquals("https://instagram.com/ghatdawnrun", createdEvent.socialLinks["instagram"])
        assertEquals("https://ghatdawn.in", createdEvent.socialLinks["website"])

        val partnerId = store.savePartnerBusiness(
            editingId = null,
            name = "Apex Moto Online",
            roles = listOf(PartnerRole.STORE),
            primaryType = GarageType.GEAR_STORE,
            tagline = "Online gear portal",
            city = "Bengaluru",
            address = "Koramangala",
            phone = "+91 80 4111 2233",
            websiteUrl = "apexmoto.in",
            hours = "10 AM - 8 PM",
            brandsText = "Rynox, AGV",
            servicesText = "Online Dispatch",
            isOnlineStore = true,
            testRidesAvailable = false,
            financeAvailable = false,
            photoUrl = null,
            state = "Karnataka",
            socialLinks = mapOf("instagram" to "@apexmoto", "whatsapp" to "9845011223")
        )
        val savedPartner = store.uiState.value.garageById(partnerId)
        assertNotNull(savedPartner)
        assertEquals("https://instagram.com/apexmoto", savedPartner?.socialLinks?.get("instagram"))
        assertEquals("https://wa.me/919845011223", savedPartner?.socialLinks?.get("whatsapp"))
        assertEquals("https://apexmoto.in", savedPartner?.socialLinks?.get("website"))

        // Direct bio editing, trimming, 500-char cap, and clearing
        store.updateMyBio("  Nandi sunrise rider & ADV tourer  ")
        assertEquals("Nandi sunrise rider & ADV tourer", store.uiState.value.currentUser.bio)

        val overLimitBio = "A".repeat(620)
        store.updateMyBio(overLimitBio)
        assertEquals(500, store.uiState.value.currentUser.bio.length)

        store.updateMyBio("   ")
        assertEquals("", store.uiState.value.currentUser.bio)
    }

    @Test
    fun v240_avatar_demoToggle_dateUtils_upiPayments_liveGps_and_partnerBookingInbox_workCorrectly() {
        val store = RideCircleStore()

        // 1. Update profile avatar
        store.updateMyAvatar("content://media/picker/0/avatar_99")
        assertEquals("content://media/picker/0/avatar_99", store.uiState.value.currentUser.avatarUrl)

        // 2. DateUtils live ISO date and daysUntil calculation
        val today = com.example.hardware.DateUtils.todayIso()
        assertTrue(Regex("""\d{4}-\d{2}-\d{2}""").matches(today))
        assertEquals(0, com.example.hardware.DateUtils.daysUntil(today, today))
        assertEquals(10, com.example.hardware.DateUtils.daysUntil("2026-11-20", "2026-11-10"))
        assertEquals(-5, com.example.hardware.DateUtils.daysUntil("2026-11-05", "2026-11-10"))
        assertEquals(999, com.example.hardware.DateUtils.daysUntil("Lifetime", today))

        // 3. UpiUriBuilder validation & URI encoding
        assertTrue(com.example.hardware.UpiUriBuilder.isValidVpa("ridecircle@okaxis"))
        assertFalse(com.example.hardware.UpiUriBuilder.isValidVpa("not-a-vpa"))
        assertNull(com.example.hardware.UpiUriBuilder.buildUpiUri("bad", "Test", 500, "Note", "REF1"))
        assertNull(com.example.hardware.UpiUriBuilder.buildUpiUri("ridecircle@okaxis", "Test", 0, "Note", "REF1"))
        val upiUri = com.example.hardware.UpiUriBuilder.buildUpiUri(
            payeeVpa = "ridecircle@okaxis",
            payeeName = "Highlander Moto",
            amountInr = 1250,
            note = "Event Pass",
            txnRef = "RC-EVT-123"
        )
        assertNotNull(upiUri)
        assertTrue(upiUri!!.startsWith("upi://pay?"))
        assertTrue(upiUri.contains("pa=ridecircle%40okaxis"))
        assertTrue(upiUri.contains("am=1250.00"))
        assertTrue(upiUri.contains("cu=INR"))

        // 4. IndianRouteCoordinates & LiveWeatherService advisory conversion
        val nandiCenter = com.example.network.IndianRouteCoordinates.resolveForRouteOrCity("Nandi Hills Sunrise Run", "Bengaluru")
        assertTrue(nandiCenter.latitude in 12.5..14.0)
        val polyline = com.example.network.IndianRouteCoordinates.routePolylinePoints("Bengaluru -> Nandi Hills", "Hebbal", 3)
        assertTrue(polyline.size >= 3)
        val snap = com.example.network.LiveWeatherSnapshot(
            locationLabel = "Nandi Hills",
            currentTempC = 22.4,
            feelsLikeC = 23.0,
            minTempC = 17.0,
            maxTempC = 26.0,
            windKmh = 14.5,
            humidityPct = 64,
            rainChancePct = 75,
            weatherCode = 63,
            isLiveApi = true
        )
        val adv = com.example.network.LiveWeatherService.toRouteAdvisory(snap, RideDifficulty.MODERATE)
        assertTrue(adv.isCaution)
        assertTrue(adv.condition.contains("Rain", ignoreCase = true))

        // 5. Event registration, club merch & store cart checkout with UPI paymentRef
        val paidEvent = store.uiState.value.events.first()
        store.registerForEvent(paidEvent.id, "v1", 1, paymentRef = "UTR99887766")
        assertTrue(store.uiState.value.currentUserId in store.uiState.value.eventById(paidEvent.id)!!.attendeeIds)

        store.buyOrClaimMerch("cm_bb_tee", "M", 1, "Pickup", paymentRef = "UTR55443322")
        assertEquals(1, store.uiState.value.merchOrders.first().quantity)

        // 6. Service booking -> populates incomingPartnerBookings for owned partner & status updates work
        val ownedGarage = store.uiState.value.businessesOwnedBy(store.uiState.value.currentUserId).first()
        val incomingBefore = store.uiState.value.incomingPartnerBookings.size
        store.createServiceBooking(
            garageId = ownedGarage.id,
            bookingType = BookingType.SERVICE,
            vehicleId = "v1",
            vehicleName = "Himalayan 450",
            packageOrModel = "Periodic 5k Service",
            dateLabel = today,
            timeSlot = "10:00 AM",
            estimatedInr = 2499,
            notes = "Check chain slack"
        )
        assertEquals(incomingBefore + 1, store.uiState.value.incomingPartnerBookings.size)
        val createdSharedBooking = store.uiState.value.incomingPartnerBookings.first()
        assertEquals("REQUESTED", createdSharedBooking.status)
        store.updateIncomingPartnerBookingStatus(createdSharedBooking.id, "CONFIRMED")
        assertEquals("CONFIRMED", store.uiState.value.incomingPartnerBookings.first { it.id == createdSharedBooking.id }.status)
        store.updateIncomingPartnerBookingStatus(createdSharedBooking.id, "COMPLETED")
        assertEquals("COMPLETED", store.uiState.value.incomingPartnerBookings.first { it.id == createdSharedBooking.id }.status)

        // 7. Cart checkout with UPI ref creates incoming partner order for owned store
        store.addToCart(ownedGarage.id, ownedGarage.name, "Motul 7100 10W40", "1L", 1150, "rc://prod_oil")
        val ordersBefore = store.uiState.value.storeOrders.size
        store.checkoutCart("Bengaluru", paymentRef = "UTR11223344")
        assertEquals(ordersBefore + 1, store.uiState.value.storeOrders.size)
        assertTrue(store.uiState.value.cartItems.isEmpty())
        assertTrue(store.uiState.value.incomingPartnerBookings.any { it.paymentRef == "UTR11223344" })

        // 8. Live GPS pack broadcasting respects privacy toggle
        store.startLiveRideSession("r1")
        assertEquals("r1", store.uiState.value.activeLiveRideId)
        store.broadcastLiveGpsPoint("r1", 13.3702, 77.6835, 68, "RIDING")
        assertTrue(store.uiState.value.livePackLocations.any { it.userId == store.uiState.value.currentUserId && it.speedKmh == 68 })
        store.stopLiveRideSession("r1")
        assertNull(store.uiState.value.activeLiveRideId)

        // 9. Demo Data toggle hides sample community data cleanly and restores it when re-enabled
        val fullPostsCount = store.uiState.value.posts.size
        store.setShowDemoData(false)
        assertFalse(store.uiState.value.settings.showDemoData)
        assertTrue(store.uiState.value.posts.size < fullPostsCount)
        store.setShowDemoData(true)
        assertTrue(store.uiState.value.settings.showDemoData)
        assertTrue(store.uiState.value.posts.size >= 100)
    }

    @Test
    fun `v241 service record stores contact person details and service bill and Google Places helpers infer correctly`() {
        val store = RideCircleStore()
        val vehicleId = store.uiState.value.vehicles.first().id

        store.addServiceLog(
            vehicleId = vehicleId,
            title = "15,000 km Major Service",
            workshop = "Teknik Motors Royal Enfield",
            odo = 15240,
            costInr = 4850,
            notes = "Engine oil, air filter, front brake pads replaced",
            serviceCenterCity = "Bengaluru",
            serviceCenterPhone = "+91 80 4123 7890",
            serviceCenterAddress = "100 Feet Road, Indiranagar, Bengaluru",
            serviceType = "Authorized Service",
            contactPersonName = "Suresh Kumar",
            contactPersonPhone = "+91 98450 11223",
            serviceBillUri = "https://firebasestorage.googleapis.com/v0/b/ridecircle/bill_15k.jpg",
            serviceBillLabel = "INV_15240_Teknik.jpg"
        )

        val savedVehicle = store.uiState.value.vehicleById(vehicleId)!!
        val latest = savedVehicle.serviceLogs.first()
        assertEquals("15,000 km Major Service", latest.title)
        assertEquals("Teknik Motors Royal Enfield", latest.workshop)
        assertEquals("Bengaluru", latest.serviceCenterCity)
        assertEquals("+91 80 4123 7890", latest.serviceCenterPhone)
        assertEquals("100 Feet Road, Indiranagar, Bengaluru", latest.serviceCenterAddress)
        assertEquals("Suresh Kumar", latest.contactPersonName)
        assertEquals("+91 98450 11223", latest.contactPersonPhone)
        assertEquals("https://firebasestorage.googleapis.com/v0/b/ridecircle/bill_15k.jpg", latest.serviceBillUri)
        assertEquals("INV_15240_Teknik.jpg", latest.serviceBillLabel)
        assertEquals(15240, savedVehicle.odometerKm)

        // Google Places helper inference & address parsing
        assertEquals(
            "Tyre / Battery",
            com.example.network.GooglePlacesService.inferServiceType("Madhus Tyre & Wheel Hub")
        )
        assertEquals(
            "Detailing / Mods",
            com.example.network.GooglePlacesService.inferServiceType("3M Car Care & Ceramic Detailing Studio")
        )
        assertEquals(
            "Authorized Service",
            com.example.network.GooglePlacesService.inferServiceType("Teknik Motors Royal Enfield Service Center")
        )
        assertEquals(
            "Independent Garage",
            com.example.network.GooglePlacesService.inferServiceType("Highlander Moto Workshop", listOf("car_repair"))
        )
        assertEquals(
            "Bengaluru",
            com.example.network.GooglePlacesService.extractCityFromAddress("100 Feet Rd, Indiranagar, Bengaluru, Karnataka 560038, India")
        )
        val mapsUrl = com.example.network.GooglePlacesService.buildGoogleMapsSearchUrl("Teknik Motors Indiranagar")
        assertTrue(mapsUrl.startsWith("https://www.google.com/maps/search/?api=1&query="))
    }

    @Test
    fun `v242 admin api key vault resolves active keys enforces kill switch and quota and aggregates usage`() {
        val vault = com.example.network.ApiKeyVaultManager
        vault.clearSession()

        val reported = mutableListOf<com.example.firebase.ApiUsageLog>()
        vault.registerUsageReporter { reported += it }

        // 1. Sync active Google Places key with daily quota = 2
        vault.updateSyncedClientKeys(
            listOf(
                com.example.firebase.ApiKeyConfig(
                    id = vault.KEY_GOOGLE_PLACES,
                    serviceName = "Google Places API (New)",
                    provider = "GOOGLE_PLACES",
                    scope = "CLIENT_APP",
                    apiKey = "TEST_KEY_1234567890_ABCD",
                    enabled = true,
                    dailyQuotaLimit = 2,
                    monthlyQuotaLimit = 100
                ),
                com.example.firebase.ApiKeyConfig(
                    id = vault.KEY_GEMINI_AI_LOGIC,
                    serviceName = "Firebase AI Logic (Gemini)",
                    provider = "GEMINI_AI_LOGIC",
                    scope = "CLIENT_APP",
                    apiKey = "",
                    enabled = false
                )
            )
        )

        assertEquals("TEST_KEY_1234567890_ABCD", vault.resolveActiveKey(vault.KEY_GOOGLE_PLACES))
        assertFalse(vault.isQuotaBlocked(vault.KEY_GOOGLE_PLACES))
        assertTrue(vault.isKeyDisabledByAdmin(vault.KEY_GEMINI_AI_LOGIC))

        // 2. Record 2 successful calls -> hits daily quota = 2
        vault.recordUsage(
            keyId = vault.KEY_GOOGLE_PLACES,
            provider = "GOOGLE_PLACES",
            endpoint = "places:autocomplete",
            status = "SUCCESS",
            httpStatus = 200,
            latencyMs = 180,
            estimatedCostMicros = vault.COST_PLACES_AUTOCOMPLETE_MICROS
        )
        vault.recordUsage(
            keyId = vault.KEY_GOOGLE_PLACES,
            provider = "GOOGLE_PLACES",
            endpoint = "places:details",
            status = "SUCCESS",
            httpStatus = 200,
            latencyMs = 240,
            estimatedCostMicros = vault.COST_PLACES_DETAILS_MICROS
        )
        assertEquals(2, reported.size)
        assertTrue(vault.isQuotaBlocked(vault.KEY_GOOGLE_PLACES))
        assertEquals("", vault.resolveActiveKey(vault.KEY_GOOGLE_PLACES))

        // 3. Masking & USD formatting helpers
        assertEquals("TEST••••••••ABCD", vault.maskApiKey("TEST_KEY_1234567890_ABCD"))
        assertEquals("Not required (App Check / Managed)", vault.maskApiKey(""))
        assertEquals("$0.0198", vault.formatMicrosToUsd(19_830L))

        // 4. Analytics summary aggregation
        val sampleLogs = listOf(
            com.example.firebase.ApiUsageLog(
                id = "l1",
                keyId = vault.KEY_GOOGLE_PLACES,
                provider = "GOOGLE_PLACES",
                endpoint = "places:autocomplete",
                userId = "u1",
                userEmail = "rider1@example.com",
                dateKey = "2026-11-24",
                monthKey = "2026-11",
                status = "SUCCESS",
                httpStatus = 200,
                latencyMs = 200,
                estimatedCostMicros = 2_830
            ),
            com.example.firebase.ApiUsageLog(
                id = "l2",
                keyId = vault.KEY_OPENSTREETMAP,
                provider = "OPENSTREETMAP",
                endpoint = "nominatim:search",
                userId = "u1",
                userEmail = "rider1@example.com",
                dateKey = "2026-11-24",
                monthKey = "2026-11",
                status = "FALLBACK",
                httpStatus = 200,
                latencyMs = 400,
                estimatedCostMicros = 0
            ),
            com.example.firebase.ApiUsageLog(
                id = "l3",
                keyId = vault.KEY_GEMINI_AI_LOGIC,
                provider = "GEMINI_AI_LOGIC",
                endpoint = "gemini:route_plan",
                userId = "u2",
                userEmail = "rider2@example.com",
                dateKey = "2026-11-23",
                monthKey = "2026-11",
                status = "SUCCESS",
                httpStatus = 200,
                latencyMs = 600,
                estimatedCostMicros = 500
            )
        )
        val summary = vault.computeUsageSummary(sampleLogs, todayKey = "2026-11-24", monthKey = "2026-11")
        assertEquals(3, summary.totalCalls)
        assertEquals(2, summary.successCalls)
        assertEquals(1, summary.fallbackCalls)
        assertEquals(66, summary.successRatePct)
        assertEquals(400, summary.avgLatencyMs)
        assertEquals(3_330L, summary.totalEstimatedCostMicros)
        assertEquals(3, summary.byProvider.size)
        assertEquals(1, summary.byKey[vault.KEY_GOOGLE_PLACES]?.todayCalls)
        assertEquals(2, summary.dailyTrend.size)
        assertEquals("rider1@example.com", summary.topCallers.first().userEmail)

        vault.clearSession()
    }

    @Test
    fun `v244 royal enfield showrooms are firestore only with zero local sample storage and valid firestore payloads`() {
        val store = RideCircleStore()
        val localGarages = store.uiState.value.garages

        // Zero of the 37 verified Royal Enfield showrooms exist in local MockData / initial state
        assertTrue(localGarages.none { it.id in RoyalEnfieldShowroomsCatalog.verifiedIds })
        assertTrue(MockData.garages.none { it.id in RoyalEnfieldShowroomsCatalog.verifiedIds })

        // Verify all 37 showrooms in the Firestore publish payload (22 Bengaluru + 15 Hyderabad)
        val blrShowrooms = RoyalEnfieldShowroomsCatalog.bengaluruShowrooms
        val hydShowrooms = RoyalEnfieldShowroomsCatalog.hyderabadShowrooms
        assertEquals(22, blrShowrooms.size)
        assertEquals(15, hydShowrooms.size)
        assertEquals(37, RoyalEnfieldShowroomsCatalog.allShowrooms.size)
        assertEquals(37, RoyalEnfieldShowroomsCatalog.verifiedIds.size)

        val validIdRegex = Regex("^[a-zA-Z0-9_\\-]+$")
        RoyalEnfieldShowroomsCatalog.allShowrooms.forEach { sr ->
            assertTrue("Invalid Firestore doc ID ${sr.id}", validIdRegex.matches(sr.id))
            assertEquals(GarageType.SHOWROOM, sr.type)
            assertTrue("Missing SHOWROOM role on ${sr.id}", PartnerRole.SHOWROOM in sr.effectiveRoles)
            assertTrue("Missing address on ${sr.id}", sr.address.length >= 25)
            assertTrue("Missing phone on ${sr.id}", sr.phone.startsWith("+91"))
            assertTrue("Missing hours on ${sr.id}", sr.hours.isNotBlank())
            assertTrue("Expected verified partner on ${sr.id}", sr.isVerifiedPartner)
            assertTrue("Expected test rides available on ${sr.id}", sr.testRidesAvailable)
            assertTrue("Expected finance available on ${sr.id}", sr.financeAvailable)
            assertTrue("Expected website on ${sr.id}", sr.websiteUrl.startsWith("https://"))
            assertTrue("Expected social links on ${sr.id}", sr.socialLinks.isNotEmpty())
            assertTrue("Expected no fake mock reviews on ${sr.id}", sr.reviews.isEmpty() && sr.reviewCount == 0)
            assertTrue("Expected at least 12 2026 RE models on ${sr.id}", sr.showroomUnits.size >= 12)
            assertTrue("Expected GMA products on ${sr.id}", sr.products.size >= 4)

            // Verify 1:1 Firestore serialization parity for Super Admin publishing
            val payload = com.example.firebase.SharedCommunityMappers.sharedPartnerToMap(
                uid = "super_admin_uid",
                partner = sr,
                isSuperAdmin = true
            )
            assertEquals(sr.id, payload["id"])
            assertEquals("APPROVED", payload["moderationStatus"])
            assertEquals(true, payload["isVerifiedPartner"])
            assertEquals("", payload["ownerUserId"])
            assertTrue((payload["showroomUnits"] as List<*>).size >= 12)
            assertTrue((payload["products"] as List<*>).size >= 4)
        }
    }

    @Test
    fun `v244 admin vault publish purge removes all mock and locally stored data while preserving real records`() {
        val store = RideCircleStore()

        // Add a real user-created vehicle
        store.saveVehicle(
            editingId = null,
            name = "My Real Himalayan 450",
            make = "Royal Enfield",
            model = "Himalayan 450",
            year = 2026,
            type = VehicleType.BIKE,
            regNo = "KA-01-RC-2026",
            odometerKm = 1200,
            specs = "452cc Sherpa • 40 PS",
            modsText = "Crash guard",
            serviceDueDate = "2027-02-15",
            nextServiceKm = 5000,
            insuranceExpiry = "2027-08-10",
            pucExpiry = "2027-05-01"
        )
        val realVehicleId = store.uiState.value.vehicles.first { it.name == "My Real Himalayan 450" }.id

        // Trigger full purge (invoked automatically when Admin Vault Publish succeeds)
        store.purgeAllMockAndLocalData(persistToCloud = false, showFeedbackToast = false)

        val after = store.uiState.value
        assertFalse(after.settings.showDemoData)
        // Only the current signed-in user remains in riders
        assertEquals(1, after.riders.size)
        assertEquals(after.currentUserId, after.riders.first().id)

        // Verify clean purge on untouched store clears 100% of mock posts too
        val freshStore = RideCircleStore()
        freshStore.purgeAllMockAndLocalData(persistToCloud = false, showFeedbackToast = false)
        assertTrue(freshStore.uiState.value.posts.isEmpty())
        assertTrue(freshStore.uiState.value.vehicles.isEmpty())

        // All mock/sample datasets are completely purged on the active store (only user-authored post remains)
        assertTrue(after.posts.none { it.id in com.example.store.LocalDataPurgeManager.mockPostIds })
        assertTrue(after.groups.isEmpty())
        assertTrue(after.rides.isEmpty())
        assertTrue(after.events.isEmpty())
        assertTrue(after.travelogues.isEmpty())
        assertTrue(after.listings.isEmpty())
        assertTrue(after.garages.isEmpty())
        assertTrue(after.clubMerch.isEmpty())
        assertTrue(after.gear.isEmpty())
        assertTrue(after.vehicleDocuments.isEmpty())
        assertTrue(after.bicycleCareLogs.isEmpty())
        assertTrue(after.serviceBookings.isEmpty())
        assertTrue(after.storeOrders.isEmpty())
        assertTrue(after.directMessageThreads.isEmpty())
        assertTrue(after.groupChats.isEmpty())
        assertTrue(after.rideChats.isEmpty())
        assertTrue(after.groupPolls.isEmpty())
        assertTrue(after.partnerInquiries.isEmpty())
        assertTrue(after.notifications.isEmpty())
        assertTrue(after.savedStoreIds.isEmpty())
        assertTrue(after.iceProfile.contacts.isEmpty())
        assertTrue(after.badges.none { it.isUnlocked || it.progress > 0 })

        // Real user-created vehicle is preserved
        assertEquals(1, after.vehicles.size)
        assertEquals(realVehicleId, after.vehicles.first().id)

        // Real Firestore-synced Royal Enfield showrooms are preserved by stripAllMockData
        val withCloudShowrooms = after.copy(garages = RoyalEnfieldShowroomsCatalog.allShowrooms)
        val reStripped = com.example.store.LocalDataPurgeManager.stripAllMockData(withCloudShowrooms)
        assertEquals(37, reStripped.garages.size)
    }

    @Test
    fun `v245 admin approved partners survive mock purge even on overlapping IDs and normalize admin type and role labels`() {
        val store = RideCircleStore()
        // Simulate a live Firestore-approved store from RideCircle Admin reusing an old sample ID
        val overlappingMockId = store.uiState.value.garages.first().id
        val preserved = com.example.store.LocalDataPurgeManager.PreservedCloudIds(
            partnerIds = setOf(overlappingMockId)
        )
        val stripped = com.example.store.LocalDataPurgeManager.stripAllMockData(
            state = store.uiState.value,
            preserveIds = preserved
        )
        assertEquals(1, stripped.garages.size)
        assertEquals(overlappingMockId, stripped.garages.first().id)

        // Verify resilient Admin type & role parsing
        assertEquals(GarageType.SHOWROOM, com.example.firebase.SharedCommunityMappers.parseGarageType("Showroom"))
        assertEquals(GarageType.SHOWROOM, com.example.firebase.SharedCommunityMappers.parseGarageType("Vehicle Showroom"))
        assertEquals(GarageType.SHOWROOM, com.example.firebase.SharedCommunityMappers.parseGarageType("authorized dealer"))
        assertEquals(GarageType.GEAR_STORE, com.example.firebase.SharedCommunityMappers.parseGarageType("Store"))
        assertEquals(GarageType.GEAR_STORE, com.example.firebase.SharedCommunityMappers.parseGarageType("Gear & Mod Store"))
        assertEquals(GarageType.SERVICE_CENTER, com.example.firebase.SharedCommunityMappers.parseGarageType("Workshop"))
        assertEquals(GarageType.TOWING, com.example.firebase.SharedCommunityMappers.parseGarageType("24x7 Breakdown Rescue"))

        val parsedRoles = com.example.firebase.SharedCommunityMappers.parsePartnerRoles(
            listOf("Showroom", "Gear & Mod Store", "Service Centre", "Breakdown")
        )
        assertTrue(PartnerRole.SHOWROOM in parsedRoles)
        assertTrue(PartnerRole.STORE in parsedRoles)
        assertTrue(PartnerRole.MECHANIC in parsedRoles)
        assertTrue(PartnerRole.TOWING in parsedRoles)
    }

    @Test
    fun `v246 gear taxonomy admin CRUD adds custom category brands models specs store presets and persists user gear under custom category`() {
        // 1. Default taxonomy contains all 10 riding gear categories, 120+ brand listings, 360+ products with specs & store presets, and ZERO duplicates
        val defaultTax = GearCatalog.defaultTaxonomy()
        assertEquals(10, defaultTax.categories.size)
        assertEquals(3, defaultTax.catalogRevision)
        assertTrue(defaultTax.totalBrandsCount >= 120)
        assertTrue(defaultTax.totalModelsCount >= 360)
        assertTrue(defaultTax.totalProductDetailsCount >= 360)
        assertEquals(10, defaultTax.storePresets.size)
        assertNotNull(defaultTax.productDetailFor("HELMET", "AGV", "K6 S"))
        assertNotNull(defaultTax.productDetailFor("RIDING_PANTS", "Rynox", "Airtex Riding Pants"))
        assertNotNull(defaultTax.productDetailFor("ARMOUR", "Alpinestars", "Tech-Air 5 Airbag Vest"))
        assertEquals(18900, defaultTax.productDetailFor("JACKET", "Rynox", "Stealth Evo 4 Jacket")?.priceInr)
        assertEquals(13950, defaultTax.productDetailFor("JACKET", "Rynox", "Outlander Pro Jacket")?.priceInr)
        assertEquals(11950, defaultTax.productDetailFor("JACKET", "Rynox", "Tornado Pro 4 Jacket")?.priceInr)
        assertEquals(12550, defaultTax.productDetailFor("RIDING_PANTS", "Rynox", "Stealth Evo 4 Pants")?.priceInr)
        assertEquals(10950, defaultTax.productDetailFor("RIDING_PANTS", "Rynox", "Downtown Pro Motorcycle Jeans (D3O)")?.priceInr)
        assertEquals(8950, defaultTax.productDetailFor("RIDING_PANTS", "Rynox", "Downtown Pro Motorcycle Jeans (Rheon)")?.priceInr)
        assertEquals(4750, defaultTax.productDetailFor("GLOVES", "Rynox", "Tornado Pro 5 Gloves (Carbon Edition)")?.priceInr)
        assertEquals(10950, defaultTax.productDetailFor("ARMOUR", "Rynox", "Quest Pro 2 Protective Base Layer – Upper")?.priceInr)
        assertEquals(7550, defaultTax.productDetailFor("LUGGAGE", "Rynox", "Navigator Tail Bag (50L WP)")?.priceInr)
        assertEquals(1990, defaultTax.productDetailFor("RAIN_BASE_LAYER", "Rynox", "H2Go Pro 4 Rain Jacket")?.priceInr)
        assertEquals(3450, defaultTax.productDetailFor("RAIN_BASE_LAYER", "Rynox", "H2Go Pro Waterproof Socks")?.priceInr)

        // Verify exact Rynox model count (68 official products across 6 categories) and ZERO duplicate brand+model pairs across all 10 categories
        val totalRynox = defaultTax.categories.sumOf { it.productDetailsForBrand("Rynox").size }
        assertEquals(68, totalRynox)
        defaultTax.categories.forEach { spec ->
            val keys = spec.productDetails.map { "${it.brand.trim().lowercase()}::${it.model.trim().lowercase()}" }
            assertEquals("Duplicate productDetails in ${spec.id}", keys.size, keys.distinct().size)
            spec.modelSuggestionsByBrand.forEach { (brand, models) ->
                val normalized = models.map { it.trim().lowercase() }
                assertEquals("Duplicate models in ${spec.id}/$brand", normalized.size, normalized.distinct().size)
            }
        }

        // 2. Serialize to Firestore catalog payload & round-trip custom category + product details
        val customSpec = GearCategoryFormSpec(
            id = "GOGGLES_EYEWEAR",
            label = "Goggles & Eyewear",
            iconKey = "STAR",
            bannerTitle = "MX Goggles & Riding Eyewear",
            bannerSubtitle = "Track anti-fog lens tint, tear-off pins, and OTG fit",
            nameLabel = "Goggles Model *",
            namePlaceholder = "e.g. Armega / Airbrake MX",
            brands = listOf("100%", "Oakley"),
            sizeLabel = "Frame Fit",
            sizeOptions = listOf("Standard", "OTG (Over Glasses)"),
            spec1Label = "Lens Spec",
            spec1Options = listOf("Dual-Pane Anti-Fog", "Prizm MX"),
            spec2Label = "Strap & Foam",
            spec2Options = listOf("Triple-Layer Foam + 48mm Silicone"),
            featureTags = listOf("Tear-Off Pins", "Roll-Off Ready"),
            conditions = listOf("Brand New", "Like New", "Good"),
            expiryLabel = "Next Lens Swap Date"
        )

        val mutated = defaultTax
            .withCategoryUpserted(customSpec)
            .withOptionAdded("GOGGLES_EYEWEAR", GearTaxonomyField.BRAND, "Leatt")
            .withProductDetailUpserted(
                "GOGGLES_EYEWEAR",
                GearProductDetail(
                    brand = "Leatt",
                    model = "Velocity 6.5 Iriz",
                    spec1 = "Bulletproof WideVision 170°",
                    spec2 = "Triple-Layer Foam + 50mm Silicone",
                    priceInr = 9999,
                    highlights = "ANSI Z87.1 impact tested, permanent anti-fog, clip-in outriggers",
                    featureTags = listOf("Tear-Off Pins", "Roll-Off Ready")
                )
            )
            .withOptionAdded("GOGGLES_EYEWEAR", GearTaxonomyField.SIZE, "Youth")
            .withOptionAdded("GOGGLES_EYEWEAR", GearTaxonomyField.FEATURE_TAG, "Nose Guard")
            .withOptionAdded("GOGGLES_EYEWEAR", GearTaxonomyField.CONDITION, "Mint")
            .withOptionAdded("GOGGLES_EYEWEAR", GearTaxonomyField.PHOTO_PRESET, "MX Goggles", photoPresetUri = "rc://gear_helmet_adv")
            .withStorePresetAdded(GearStorePreset("Apex Gear Lab", "https://apexgearlab.in", isOnline = true))

        assertEquals(11, mutated.categories.size)
        val gogglesSpec = mutated.specForId("GOGGLES_EYEWEAR")
        assertEquals("Goggles & Eyewear", gogglesSpec.label)
        assertTrue("Leatt" in gogglesSpec.brands)
        assertTrue("Velocity 6.5 Iriz" in mutated.modelSuggestionsFor("GOGGLES_EYEWEAR", "Leatt"))
        assertEquals(9999, mutated.productDetailFor("GOGGLES_EYEWEAR", "Leatt", "Velocity 6.5 Iriz")?.priceInr)
        assertTrue("Bulletproof WideVision 170°" in gogglesSpec.spec1Options)
        assertTrue("Youth" in gogglesSpec.sizeOptions)
        assertTrue("Nose Guard" in gogglesSpec.featureTags)
        assertTrue("Mint" in gogglesSpec.conditions)
        assertTrue(mutated.storePresets.any { it.name == "Apex Gear Lab" && it.isOnline })

        val catalogMap = com.example.firebase.SharedCommunityMappers.gearTaxonomyToCatalogMap(
            taxonomy = mutated,
            updatedBy = com.example.firebase.AdminBackendContract.SUPER_ADMIN_EMAIL
        )
        assertEquals(com.example.firebase.AdminBackendContract.DOC_GEAR_TAXONOMY, catalogMap["id"])
        assertEquals(com.example.firebase.AdminBackendContract.CATALOG_TYPE_GEAR, catalogMap["catalogType"])
        assertEquals(true, catalogMap["isActive"])
        @Suppress("UNCHECKED_CAST")
        val entries = catalogMap["entries"] as List<Map<String, Any?>>
        assertEquals(11, entries.size)
        val roundTripped = com.example.firebase.SharedCommunityMappers.mapToGearCategorySpec(entries.last(), 10)
        assertNotNull(roundTripped)
        assertEquals("GOGGLES_EYEWEAR", roundTripped?.id)
        assertEquals("Goggles & Eyewear", roundTripped?.label)
        assertTrue("Leatt" in roundTripped?.brands.orEmpty())
        assertEquals(9999, roundTripped?.productDetailFor("Leatt", "Velocity 6.5 Iriz")?.priceInr)

        // 3. Upgrading a Rev-2 cloud catalog with legacy Rynox aliases + stale MRPs prunes duplicates, applies official MRPs, and preserves custom Admin entries
        val legacyJacketSpec = defaultTax.specForId("JACKET").copy(
            modelSuggestionsByBrand = mapOf("Rynox" to listOf("Tornado Pro 4", "Stealth Evo 3", "Custom Club Edition Jacket")),
            productDetails = listOf(
                GearProductDetail("Rynox", "Tornado Pro 4", "CE Level 2", "High-Airflow Mesh", 8950, "Old rev2 entry"),
                GearProductDetail("Rynox", "Stealth Evo 3", "CE Level 2", "All-Season Touring", 12950, "Old rev2 entry"),
                GearProductDetail("Rynox", "Custom Club Edition Jacket", "CE Level 2", "High-Airflow Mesh", 9999, "Admin custom item")
            )
        )
        val legacyArmourSpec = defaultTax.specForId("ARMOUR").copy(
            modelSuggestionsByBrand = mapOf("Rynox" to listOf("Bastion Bionic Knee Guards")),
            productDetails = listOf(
                GearProductDetail("Rynox", "Bastion Bionic Knee Guards", "CE Level 2 Knee/Shin", "Knee & Shin Guards", 4450, "Old rev2 price")
            )
        )
        val legacyPartial = GearTaxonomyCatalog(
            version = 2,
            catalogRevision = 2,
            categories = listOf(legacyJacketSpec, legacyArmourSpec, customSpec)
        )
        val upgraded = legacyPartial.mergeWithDefaults(defaultTax)
        assertEquals(11, upgraded.categories.size)
        assertEquals(3, upgraded.catalogRevision)
        assertTrue(upgraded.categories.any { it.id == "GOGGLES_EYEWEAR" })
        // Legacy Rynox jacket aliases pruned, official Stealth Evo 4 + Tornado Pro 4 Jacket present, custom admin item preserved!
        val upgradedRynoxJackets = upgraded.productDetailsFor("JACKET", "Rynox").map { it.model }
        assertFalse("Tornado Pro 4" in upgradedRynoxJackets)
        assertFalse("Stealth Evo 3" in upgradedRynoxJackets)
        assertTrue("Tornado Pro 4 Jacket" in upgradedRynoxJackets)
        assertTrue("Stealth Evo 4 Jacket" in upgradedRynoxJackets)
        assertTrue("Custom Club Edition Jacket" in upgradedRynoxJackets)
        assertEquals(11, upgradedRynoxJackets.size) // 10 official + 1 custom admin item, zero duplicates
        assertFalse("Tornado Pro 4" in upgraded.modelSuggestionsFor("JACKET", "Rynox"))
        // Official MRP updated from stale 4450 -> 3950 for Bastion Bionic Knee Guards
        assertEquals(3950, upgraded.productDetailFor("ARMOUR", "Rynox", "Bastion Bionic Knee Guards")?.priceInr)
        assertTrue(upgraded.totalProductDetailsCount >= 360)

        // 4. Removing an option and a custom category works cleanly; built-in categories soft-disable
        val afterOptionRemove = mutated.withOptionRemoved("GOGGLES_EYEWEAR", GearTaxonomyField.SIZE, "Youth")
        assertFalse("Youth" in afterOptionRemove.specForId("GOGGLES_EYEWEAR").sizeOptions)
        val afterBuiltInDisable = afterOptionRemove.withCategoryRemoved("LUGGAGE")
        assertFalse(afterBuiltInDisable.specForId("LUGGAGE").isActive)
        val afterCustomDelete = afterBuiltInDisable.withCategoryRemoved("GOGGLES_EYEWEAR")
        assertTrue(afterCustomDelete.categories.none { it.id == "GOGGLES_EYEWEAR" })

        // 5. RideCircleStore enforces Super Admin RBAC on admin taxonomy writes & saves user gear under custom categories
        val store = RideCircleStore()
        store.upsertAdminGearCategory(customSpec, isNew = true)
        assertFalse(store.uiState.value.gearTaxonomy.categories.any { it.id == "GOGGLES_EYEWEAR" })

        store.saveGearItem(
            editingId = null,
            category = GearCategory.JACKET,
            name = "Airtex Riding Pants",
            brand = "Rynox",
            size = "32 (M)",
            purchaseDate = "2026-11-26",
            expiryDate = "2029-11-26",
            condition = "Brand New",
            specsSummary = "CE Class AA • Level 2 Knee/Hip",
            storeName = "Rynox Gear Store",
            storeWebsite = "https://www.rynoxgear.com",
            isOnlinePurchase = true,
            categoryId = "RIDING_PANTS",
            categoryLabel = "Riding Pants"
        )
        val savedGear = store.uiState.value.gear.first { it.name == "Airtex Riding Pants" }
        assertEquals("RIDING_PANTS", savedGear.effectiveCategoryId)
        assertEquals("Riding Pants", savedGear.effectiveCategoryLabel)
        assertEquals("Rynox", savedGear.brand)
    }

    @Test
    fun `v249 accessory taxonomy admin CRUD adds custom category subcategories brands products photo and store presets and persists user mods`() {
        // 1. Default taxonomy contains all 11 mod/accessory categories, expanded Rev 2 Indian & global brands, products, photo presets & 14 store presets with ZERO duplicates
        val defaultTax = AccessoryCatalog.defaultTaxonomy()
        assertEquals(11, defaultTax.categories.size)
        assertTrue(defaultTax.catalogRevision >= 3)
        assertEquals(AccessoryCatalog.CATALOG_REVISION, defaultTax.catalogRevision)
        assertTrue(defaultTax.totalSubCategoriesCount >= 25)
        assertTrue("Expected >= 100 brand entries, got ${defaultTax.totalBrandsCount}", defaultTax.totalBrandsCount >= 100)
        assertTrue("Expected >= 210 product entries, got ${defaultTax.totalProductsCount}", defaultTax.totalProductsCount >= 210)
        assertEquals(14, defaultTax.storePresets.size)

        // Spot-check newly added Rev 2 top Indian & global brands across categories
        assertTrue("Auto Engina" in defaultTax.brandsFor("PROTECTION_ARMOR", "Crash Guards & Engine Bars", VehicleType.BIKE))
        assertTrue("Yoshimura" in defaultTax.brandsFor("EXHAUST_PERFORMANCE", "Slip-On & Full Exhaust Systems", VehicleType.BIKE))
        assertTrue("Reise Moto" in defaultTax.brandsFor("TYRES_WHEELS", "Moto ADV, Sport & Touring Tyres", VehicleType.BIKE))
        assertTrue("Dunlop" in defaultTax.brandsFor("TYRES_WHEELS", "Moto ADV, Sport & Touring Tyres", VehicleType.BIKE))
        assertTrue("Galfer" in defaultTax.brandsFor("BRAKING_DRIVETRAIN", "Moto Calipers, Pads & Braided Lines", VehicleType.BIKE))
        assertTrue("RK Takasago" in defaultTax.brandsFor("BRAKING_DRIVETRAIN", "Moto Chains & Sprockets", VehicleType.BIKE))
        assertTrue("Touratech Suspension" in defaultTax.brandsFor("SUSPENSION_CHASSIS", "Monoshocks & Fork Cartridge Kits", VehicleType.BIKE))
        assertTrue("SW-Motech" in defaultTax.brandsFor("LUGGAGE_RACKS", "Moto Pannier Racks & Hard Cases", VehicleType.BIKE))
        assertTrue("Oxford" in defaultTax.brandsFor("ERGONOMICS_CONTROLS", "Moto Handlebar Risers & Grips", VehicleType.BIKE))
        assertTrue("Xena" in defaultTax.brandsFor("RECOVERY_OFFROAD", "Locks, Inflators & Roadside Recovery", VehicleType.BIKE))
        assertTrue("Aoocci" in defaultTax.brandsFor("NAVIGATION_MOUNT", "Moto Cockpit Displays & Adventure GPS", VehicleType.BIKE))
        assertTrue("3M India" in defaultTax.brandsFor("STYLING_DETAILING", "PPF & Ceramic Paint Protection", VehicleType.BIKE))
        assertTrue("Vittoria" in defaultTax.brandsFor("TYRES_WHEELS", "Road, Gravel & MTB Tubeless Tyres", VehicleType.BICYCLE))
        assertTrue("All Mountain Style" in defaultTax.brandsFor("PROTECTION_ARMOR", "Bicycle Frame Guards & Mudguards", VehicleType.BICYCLE))

        val categoryIds = defaultTax.categories.map { it.id.trim().uppercase() }
        assertEquals("Duplicate accessory categories found", categoryIds.size, categoryIds.distinct().size)
        defaultTax.categories.forEach { spec ->
            assertTrue("Expected photo presets in ${spec.id}", spec.photoPresets.isNotEmpty())
            val subNames = spec.subCategories.map { it.name.trim().lowercase() }
            assertEquals("Duplicate subcategories in ${spec.id}", subNames.size, subNames.distinct().size)
            spec.subCategories.forEach { sub ->
                val brandKeys = sub.brands.map { it.trim().lowercase() }
                assertEquals("Duplicate brands in ${spec.id}/${sub.name}", brandKeys.size, brandKeys.distinct().size)
                sub.brands.forEach { br ->
                    assertTrue(
                        "Brand '$br' in ${spec.id}/${sub.name} has no products",
                        sub.productsByBrand[br].orEmpty().isNotEmpty()
                    )
                }
                sub.productsByBrand.forEach { (brand, products) ->
                    val prodKeys = products.map { it.name.trim().lowercase() }
                    assertEquals("Duplicate products in ${spec.id}/${sub.name}/$brand", prodKeys.size, prodKeys.distinct().size)
                }
            }
        }

        // 2. Full Admin CRUD mutators + Firestore catalog payload round-trip
        val customCategory = AccessoryCategorySpec(
            category = AccessoryCategory.NAVIGATION_MOUNT,
            bannerTitle = "Telemetry & OBD Upgrades",
            bannerSubtitle = "ECU scanners, lap timers & diagnostic loggers",
            subCategories = emptyList(),
            id = "TELEMETRY_SENSORS",
            label = "Telemetry & OBD",
            iconKey = "SPEED",
            vehicleTypes = setOf(VehicleType.BIKE, VehicleType.BICYCLE),
            photoPresets = listOf(AccessoryPhotoPreset("OBD Dongle", "rc://acc_tpms")),
            sortOrder = 11,
            isActive = true
        )
        val mutated = defaultTax
            .withCategoryUpserted(customCategory)
            .withSubCategoryUpserted(
                categoryId = "TELEMETRY_SENSORS",
                subCategoryName = "OBD2 Diagnostic Scanners",
                vehicleTypes = setOf(VehicleType.BIKE)
            )
            .withBrandAdded("TELEMETRY_SENSORS", "OBD2 Diagnostic Scanners", "OBDLink")
            .withBrandAdded("TELEMETRY_SENSORS", "OBD2 Diagnostic Scanners", "obdlink") // duplicate ignored
            .withProductUpserted(
                categoryId = "TELEMETRY_SENSORS",
                subCategoryName = "OBD2 Diagnostic Scanners",
                product = AccessoryProductOption(
                    brand = "OBDLink",
                    name = "LX Bluetooth 6-Pin Euro5",
                    priceInr = 9500,
                    vehicleTypes = setOf(VehicleType.BIKE),
                    specsHint = "Live ECU telemetry, fault code clear & datalogging"
                )
            )
            .withPhotoPresetAdded("TELEMETRY_SENSORS", "ECU Harness", "rc://acc_usb_charger")
            .withStorePresetAdded(AccessoryStorePreset("MotoTech Telemetry India", "https://mototech.in", isOnline = true))

        assertEquals(12, mutated.categories.size)
        val telemetrySpec = mutated.specForId("TELEMETRY_SENSORS")
        assertEquals("Telemetry & OBD", telemetrySpec.label)
        assertEquals(2, telemetrySpec.subCategories.size) // Auto-created "General Telemetry & OBD" + "OBD2 Diagnostic Scanners"
        assertTrue(telemetrySpec.subCategories.any { it.name == "OBD2 Diagnostic Scanners" })
        assertEquals(listOf("OBDLink"), mutated.brandsFor("TELEMETRY_SENSORS", "OBD2 Diagnostic Scanners", VehicleType.BIKE))
        val addedProduct = mutated.productsFor("TELEMETRY_SENSORS", "OBD2 Diagnostic Scanners", "OBDLink", VehicleType.BIKE)
            .firstOrNull { it.name == "LX Bluetooth 6-Pin Euro5" }
        assertNotNull(addedProduct)
        assertEquals(9500, addedProduct?.priceInr)
        assertEquals(2, telemetrySpec.photoPresets.size)
        assertTrue(mutated.storePresets.any { it.name == "MotoTech Telemetry India" && it.isOnline })

        // Verify Firestore serialization parity matching isValidMasterCatalog in firestore.rules
        val catalogMap = com.example.firebase.SharedCommunityMappers.accessoryTaxonomyToCatalogMap(
            taxonomy = mutated,
            updatedBy = com.example.firebase.AdminBackendContract.SUPER_ADMIN_EMAIL
        )
        assertEquals(com.example.firebase.AdminBackendContract.DOC_ACCESSORY_TAXONOMY, catalogMap["id"])
        assertEquals(com.example.firebase.AdminBackendContract.CATALOG_TYPE_ACCESSORY, catalogMap["catalogType"])
        assertEquals(true, catalogMap["isActive"])
        @Suppress("UNCHECKED_CAST")
        val entries = catalogMap["entries"] as List<Map<String, Any?>>
        assertEquals(12, entries.size)
        val roundTripped = com.example.firebase.SharedCommunityMappers.mapToAccessoryCategorySpec(entries.last(), 11)
        assertNotNull(roundTripped)
        assertEquals("TELEMETRY_SENSORS", roundTripped?.id)
        assertEquals("Telemetry & OBD", roundTripped?.label)
        assertEquals("SPEED", roundTripped?.iconKey)
        assertEquals(false, roundTripped?.isBuiltIn)
        val rtProducts = roundTripped?.subCategories
            ?.firstOrNull { it.name == "OBD2 Diagnostic Scanners" }
            ?.productsByBrand?.get("OBDLink").orEmpty()
        assertEquals(1, rtProducts.size)
        assertEquals("LX Bluetooth 6-Pin Euro5", rtProducts.first().name)
        assertEquals(9500, rtProducts.first().priceInr)

        // 3. Revision-safe mergeWithDefaults upgrades Rev 1 cloud catalog to Rev 2 and preserves Admin custom items with zero duplicates
        val partialCloud = AccessoryTaxonomyCatalog(
            version = 1,
            catalogRevision = 1,
            categories = listOf(telemetrySpec),
            storePresets = listOf(AccessoryStorePreset("MotoTech Telemetry India", "https://mototech.in", isOnline = true))
        )
        val merged = partialCloud.mergeWithDefaults(defaultTax)
        assertEquals(12, merged.categories.size)
        assertEquals(AccessoryCatalog.CATALOG_REVISION, merged.catalogRevision)
        assertTrue(merged.categories.any { it.id == "TELEMETRY_SENSORS" })
        assertTrue(merged.categories.any { it.id == "PROTECTION_ARMOR" })
        assertEquals(15, merged.storePresets.size)

        // 4. Removals: product, brand, subcategory, built-in soft-disable, and custom category hard-delete
        val afterProductRemove = mutated.withProductRemoved("TELEMETRY_SENSORS", "OBD2 Diagnostic Scanners", "OBDLink", "LX Bluetooth 6-Pin Euro5")
        assertTrue(afterProductRemove.productsFor("TELEMETRY_SENSORS", "OBD2 Diagnostic Scanners", "OBDLink", VehicleType.BIKE).isEmpty())
        val afterBrandRemove = afterProductRemove.withBrandRemoved("TELEMETRY_SENSORS", "OBD2 Diagnostic Scanners", "OBDLink")
        assertTrue(afterBrandRemove.brandsFor("TELEMETRY_SENSORS", "OBD2 Diagnostic Scanners", VehicleType.BIKE).isEmpty())
        val afterSubRemove = afterBrandRemove.withSubCategoryRemoved("TELEMETRY_SENSORS", "OBD2 Diagnostic Scanners")
        assertTrue(afterSubRemove.specForId("TELEMETRY_SENSORS").subCategories.none { it.name == "OBD2 Diagnostic Scanners" })
        val afterBuiltInDisable = afterSubRemove.withCategoryRemoved("EXHAUST_PERFORMANCE")
        assertFalse(afterBuiltInDisable.specForId("EXHAUST_PERFORMANCE").isActive)
        val afterCustomDelete = afterBuiltInDisable.withCategoryRemoved("TELEMETRY_SENSORS")
        assertTrue(afterCustomDelete.categories.none { it.id == "TELEMETRY_SENSORS" })

        // 5. RideCircleStore enforces Super Admin RBAC on admin accessory taxonomy writes & saves mods under custom category
        val store = RideCircleStore()
        store.upsertAdminAccessoryCategory(customCategory, isNew = true)
        assertFalse(store.uiState.value.accessoryTaxonomy.categories.any { it.id == "TELEMETRY_SENSORS" })

        store.saveVehicleAccessory(
            vehicleId = "v1",
            editingAccessoryId = null,
            category = AccessoryCategory.NAVIGATION_MOUNT,
            subCategory = "OBD2 Diagnostic Scanners",
            brand = "OBDLink",
            productName = "LX Bluetooth 6-Pin Euro5",
            notes = "Live AFR & coolant temp logging",
            priceInr = 9500,
            installedDate = "2026-11-26",
            photos = listOf("rc://acc_tpms"),
            postToFeed = false,
            storeName = "MotoTech Telemetry India",
            storeWebsite = "https://mototech.in",
            isOnlinePurchase = true,
            categoryId = "TELEMETRY_SENSORS",
            categoryLabel = "Telemetry & OBD"
        )
        val savedMod = store.uiState.value.vehicleById("v1")!!.effectiveAccessories.first { it.productName == "LX Bluetooth 6-Pin Euro5" }
        assertEquals("TELEMETRY_SENSORS", savedMod.effectiveCategoryId)
        assertEquals("Telemetry & OBD", savedMod.effectiveCategoryLabel)
        assertEquals("OBDLink LX Bluetooth 6-Pin Euro5", savedMod.displayTitle)
    }

    @Test
    fun `v2411 verified Bengaluru Rynox exclusive stores have complete details 68 official products zero duplicates and Firestore parity`() {
        val stores = RynoxStoresCatalog.bengaluruStores
        assertEquals(4, stores.size)
        assertEquals(4, RynoxStoresCatalog.verifiedIds.size)

        // Never duplicated in local MockData or RoyalEnfieldShowroomsCatalog
        assertTrue(MockData.garages.none { it.id in RynoxStoresCatalog.verifiedIds })
        assertTrue(RoyalEnfieldShowroomsCatalog.verifiedIds.none { it in RynoxStoresCatalog.verifiedIds })

        // Distinct IDs, names, addresses, phones, and Instagram URLs
        assertEquals(4, stores.map { it.id }.distinct().size)
        assertEquals(4, stores.map { it.name.trim().lowercase() }.distinct().size)
        assertEquals(4, stores.map { it.address.trim().lowercase() }.distinct().size)
        assertEquals(4, stores.map { it.phone.filter { ch -> ch.isDigit() }.takeLast(10) }.distinct().size)
        assertEquals(4, stores.map { it.socialLinks["instagram"] }.distinct().size)

        val validIdRegex = Regex("^[a-zA-Z0-9_\\-]+$")
        stores.forEach { st ->
            assertTrue("Invalid Firestore doc ID ${st.id}", validIdRegex.matches(st.id))
            assertEquals(GarageType.GEAR_STORE, st.type)
            assertEquals(listOf(PartnerRole.STORE), st.effectiveRoles)
            assertEquals("Bengaluru", st.city)
            assertEquals("Karnataka", st.state)
            assertEquals(listOf("Rynox"), st.brands)
            assertTrue("Expected full street address on ${st.id}", st.address.length >= 40)
            assertTrue("Expected +91 phone on ${st.id}", st.phone.startsWith("+91"))
            assertTrue("Expected verified partner flag on ${st.id}", st.isVerifiedPartner)
            assertTrue("Expected no fake reviews on ${st.id}", st.reviews.isEmpty() && st.reviewCount == 0)
            assertTrue("Expected store Instagram link on ${st.id}", st.socialLinks["instagram"]?.startsWith("https://instagram.com/rynox.store.") == true)
            assertTrue("Expected valid photo asset on ${st.id}", com.example.ui.components.DummyMediaResolver.resolvePhoto(st.photoUrl, st.name).drawableRes != 0)

            // Every store carries all 68 official Rynox gear items with verified MRPs and ZERO duplicates
            assertEquals("Expected 68 official Rynox products on ${st.id}", 68, st.products.size)
            val prodKeys = st.products.map { "${it.categoryName.lowercase()}::${it.productName.trim().lowercase()}" }
            assertEquals("Duplicate products on ${st.id}", prodKeys.size, prodKeys.distinct().size)
            assertTrue("All Rynox products should have MRP > 0", st.products.all { it.priceInr > 0 && it.mrpInr == it.priceInr })

            // Verify 1:1 Firestore serialization parity matching isValidSharedPartner in firestore.rules
            val payload = com.example.firebase.SharedCommunityMappers.sharedPartnerToMap(
                uid = "super_admin_uid",
                partner = st,
                isSuperAdmin = true
            )
            assertEquals(st.id, payload["id"])
            assertEquals("APPROVED", payload["moderationStatus"])
            assertEquals(true, payload["isVerifiedPartner"])
            assertEquals("", payload["ownerUserId"])
            @Suppress("UNCHECKED_CAST")
            val mappedProducts = payload["products"] as List<Map<String, Any>>
            assertEquals(68, mappedProducts.size)
        }

        // Verify Firestore-synced Rynox stores survive LocalDataPurgeManager.stripAllMockData
        val store = RideCircleStore()
        val withRynox = store.uiState.value.copy(garages = store.uiState.value.garages + stores)
        val stripped = com.example.store.LocalDataPurgeManager.stripAllMockData(withRynox)
        assertEquals(4, stripped.garages.size)
        assertEquals(RynoxStoresCatalog.verifiedIds, stripped.garages.map { it.id }.toSet())
    }

    @Test
    fun `v2412 complete Zana lineup has 39 unique products across 9 categories zero duplicates and seamless Firestore rev3 upgrade`() {
        val defaultTax = AccessoryCatalog.defaultTaxonomy()
        assertEquals(3, AccessoryCatalog.CATALOG_REVISION)
        assertEquals(3, defaultTax.catalogRevision)

        // Collect every Zana product across the entire Mods & Accessories taxonomy
        val zanaEntries = mutableListOf<Triple<String, String, AccessoryProductOption>>()
        defaultTax.categories.forEach { cat ->
            cat.subCategories.forEach { sub ->
                val brandMatches = sub.brands.filter { it.equals("Zana", ignoreCase = true) }
                val prods = sub.productsByBrand.entries
                    .firstOrNull { it.key.equals("Zana", ignoreCase = true) }
                    ?.value.orEmpty()
                if (prods.isNotEmpty()) {
                    assertEquals("Zana should appear exactly once in brands for ${sub.name}", 1, brandMatches.size)
                    prods.forEach { p -> zanaEntries.add(Triple(cat.id, sub.name, p)) }
                }
            }
        }

        // Exact 39 official Zana products across 8 categories and 13 subcategories, zero duplicates globally
        assertEquals(39, zanaEntries.size)
        assertEquals(8, zanaEntries.map { it.first }.distinct().size)
        assertEquals(13, zanaEntries.map { it.second }.distinct().size)
        val normalizedNames = zanaEntries.map { it.third.name.trim().lowercase() }
        assertEquals("Duplicate Zana product detected", normalizedNames.size, normalizedNames.distinct().size)
        assertTrue("All Zana products must have MRP > 0 and non-blank specs", zanaEntries.all { it.third.priceInr > 0 && it.third.specsHint.isNotBlank() })

        // Spot-check key Zana lines across categories (Hard Luggage, Racks, Protection, Lighting, Ergonomics, Cockpit, Stands)
        val byName = zanaEntries.associate { it.third.name to it.third }
        assertEquals(12999, byName["45L Aluminium Top Box + Base Plate"]?.priceInr)
        assertEquals(15499, byName["55L Aluminium Top Box + Base Plate"]?.priceInr)
        assertEquals(32999, byName["36L Aluminium Panniers (Side Box Pair + Frame)"]?.priceInr)
        assertEquals(3799, byName["32L ABS Plastic Top Box + Base Plate"]?.priceInr)
        assertEquals(7299, byName["45L ABS / Nomada Top Box + Backrest"]?.priceInr)
        assertEquals(1049, byName["Front Fork Sliders"]?.priceInr)
        assertEquals(1299, byName["Rear Master Cylinder Protector"]?.priceInr)
        assertEquals(1299, byName["Auxiliary / Fog Light Mounting Bracket Kit"]?.priceInr)
        assertEquals(1799, byName["Ergonomic Wide Footpegs / Rear Footrest (Pair)"]?.priceInr)
        assertEquals(1999, byName["Bike-Specific Aluminium GPS / Navigation Mount"]?.priceInr)
        assertEquals(3999, byName["Universal Rear Paddock Stand"]?.priceInr)
        assertEquals(999, byName["Front Mudguard Riser Kit"]?.priceInr)

        // Verify Firestore serialization + deserialization round-trip keeps all 39 Zana products with zero duplicates
        val catalogPayload = com.example.firebase.SharedCommunityMappers.accessoryTaxonomyToCatalogMap(
            taxonomy = defaultTax,
            updatedBy = "aprico.blr@gmail.com"
        )
        @Suppress("UNCHECKED_CAST")
        val rawEntries = catalogPayload["entries"] as List<Map<String, Any?>>
        val roundTrippedCats = rawEntries.mapIndexedNotNull { idx, raw ->
            com.example.firebase.SharedCommunityMappers.mapToAccessoryCategorySpec(raw, idx)
        }
        val rtZanaNames = roundTrippedCats.flatMap { cat ->
            cat.subCategories.flatMap { sub -> sub.productsByBrand["Zana"].orEmpty() }
        }.map { it.name.trim().lowercase() }
        assertEquals(39, rtZanaNames.size)
        assertEquals(39, rtZanaNames.distinct().size)

        // Verify Rev 2 -> Rev 3 cloud auto-upgrade refreshes old Zana MRPs, adds all 26 new Zana models,
        // preserves Admin custom Zana products, and produces ZERO duplicates
        val legacyRev2Protection = defaultTax.specForId("PROTECTION_ARMOR").let { spec ->
            spec.copy(
                subCategories = spec.subCategories.map { sub ->
                    if (sub.name == "Crash Guards & Engine Bars") {
                        sub.copy(
                            productsByBrand = sub.productsByBrand + (
                                "Zana" to listOf(
                                    AccessoryProductOption("Zana", "Crash Guard with Delrin Sliders", 6899, setOf(VehicleType.BIKE), "Legacy rev2 entry"),
                                    AccessoryProductOption("Zana", "Custom Admin Rally Cage", 8999, setOf(VehicleType.BIKE), "Admin added custom item")
                                )
                            )
                        )
                    } else sub
                }
            )
        }
        val cloudRev2 = AccessoryTaxonomyCatalog(
            version = 2,
            catalogRevision = 2,
            categories = listOf(legacyRev2Protection)
        )
        val upgraded = cloudRev2.mergeWithDefaults(defaultTax)
        assertEquals(3, upgraded.catalogRevision)
        val upgradedCrashGuards = upgraded.productsFor("PROTECTION_ARMOR", "Crash Guards & Engine Bars", "Zana", VehicleType.BIKE)
        assertEquals(4, upgradedCrashGuards.size) // 3 official + 1 preserved Admin custom item, zero duplicates
        assertEquals(4899, upgradedCrashGuards.first { it.name == "Crash Guard with Delrin Sliders" }.priceInr)
        assertTrue(upgradedCrashGuards.any { it.name == "Custom Admin Rally Cage" })
        val totalUpgradedZana = upgraded.categories.flatMap { cat ->
            cat.subCategories.flatMap { sub -> sub.productsByBrand["Zana"].orEmpty() }
        }
        assertEquals(40, totalUpgradedZana.size)
        assertEquals(40, totalUpgradedZana.map { it.name.trim().lowercase() }.distinct().size)
    }

    @Test
    fun `v2413 admin gear product edit rename preserves zero duplicates and user gear add edit delete updates count`() {
        // 1. Admin Vault Gear tab edit & rename updates specs/MRP cleanly without leaving ghost duplicates
        val defaultTax = GearCatalog.defaultTaxonomy()
        val beforeModels = defaultTax.modelSuggestionsFor("JACKET", "Rynox")
        assertTrue("Air GT 4 Jacket" in beforeModels)

        val editedTax = defaultTax.withProductDetailUpserted(
            categoryId = "JACKET",
            detail = GearProductDetail(
                brand = "Rynox",
                model = "Air GT 4 Pro Jacket",
                spec1 = "CE Level 2",
                spec2 = "Mesh Airflow",
                priceInr = 7499,
                highlights = "Updated Knox Microlock + Abrasion Mesh"
            ),
            previousModel = "Air GT 4 Jacket"
        )
        val afterModels = editedTax.modelSuggestionsFor("JACKET", "Rynox")
        assertEquals(beforeModels.size, afterModels.size)
        assertFalse("Air GT 4 Jacket" in afterModels)
        assertTrue("Air GT 4 Pro Jacket" in afterModels)
        assertEquals(7499, editedTax.productDetailFor("JACKET", "Rynox", "Air GT 4 Pro Jacket")?.priceInr)
        assertNull(editedTax.productDetailFor("JACKET", "Rynox", "Air GT 4 Jacket"))

        // 2. Admin delete removes the gear product from both model suggestions and product details
        val afterDeleteTax = editedTax.withOptionRemoved("JACKET", GearTaxonomyField.MODEL, "Air GT 4 Pro Jacket", "Rynox")
        assertFalse("Air GT 4 Pro Jacket" in afterDeleteTax.modelSuggestionsFor("JACKET", "Rynox"))
        assertNull(afterDeleteTax.productDetailFor("JACKET", "Rynox", "Air GT 4 Pro Jacket"))

        // 3. User Profile / Gear tab add, edit, and delete updates user gear count accurately
        val store = RideCircleStore()
        val initialCount = store.uiState.value.gear.count { it.ownerId == store.uiState.value.currentUserId }
        store.saveGearItem(
            editingId = null,
            category = GearCategory.JACKET,
            name = "Stealth Evo 4 Jacket",
            brand = "Rynox",
            size = "L",
            purchaseDate = "2026-11-27",
            expiryDate = null,
            condition = "Brand New",
            specsSummary = "CE Level 2 • All-Season",
            photos = listOf("rc://gear_jacket_mesh"),
            storeName = "Rynox Exclusive Store — HSR Layout",
            storeWebsite = "https://rynoxgear.com",
            isOnlinePurchase = false
        )
        val added = store.uiState.value.gear.first { it.name == "Stealth Evo 4 Jacket" }
        assertEquals(initialCount + 1, store.uiState.value.gear.count { it.ownerId == store.uiState.value.currentUserId })

        store.saveGearItem(
            editingId = added.id,
            category = GearCategory.JACKET,
            name = "Stealth Evo 4 Touring Jacket",
            brand = "Rynox",
            size = "XL",
            purchaseDate = "2026-11-27",
            expiryDate = null,
            condition = "Like New",
            specsSummary = "CE Level 2 • Touring",
            photos = listOf("rc://gear_jacket_mesh"),
            storeName = "Rynox Exclusive Store — HSR Layout",
            storeWebsite = "https://rynoxgear.com",
            isOnlinePurchase = false
        )
        assertEquals("Stealth Evo 4 Touring Jacket", store.uiState.value.gearById(added.id)?.name)
        assertEquals("XL", store.uiState.value.gearById(added.id)?.size)

        store.removeGearItem(added.id)
        assertNull(store.uiState.value.gearById(added.id))
        assertEquals(initialCount, store.uiState.value.gear.count { it.ownerId == store.uiState.value.currentUserId })
    }

    @Test
    fun `v2414 gear accessory and vehicle auto-posts serialize cleanly for public shared posts feed`() {
        val store = RideCircleStore()
        val uid = "rider_public_feed_uid"

        // 1. Adding Gear generates an auto-post valid for shared /posts with APPROVED status
        val initialPosts = store.uiState.value.posts.size
        store.saveGearItem(
            editingId = null,
            category = GearCategory.HELMET,
            name = "Apex Venom Helmet",
            brand = "Axor",
            size = "M",
            purchaseDate = "2026-11-28",
            expiryDate = "2031-11-28",
            condition = "Brand New",
            specsSummary = "ECE 22.06 • Dual Visor",
            photos = listOf("rc://gear_helmet_fullface"),
            storeName = "Bikenbiker BLR",
            storeWebsite = "https://bikenbiker.com",
            isOnlinePurchase = false
        )
        assertEquals(initialPosts + 1, store.uiState.value.posts.size)
        val gearPost = store.uiState.value.posts.first()
        val gearSharedMap = com.example.firebase.SharedCommunityMappers.sharedPostToMap(uid, gearPost)
        assertEquals(com.example.firebase.AdminBackendContract.STATUS_APPROVED, gearSharedMap["moderationStatus"])
        assertEquals(uid, gearSharedMap["userId"])
        assertTrue((gearSharedMap["caption"] as String).contains("Apex Venom Helmet"))
        assertEquals("gear_post_detail/${gearPost.id}", gearSharedMap["linkedRoute"])

        // 2. Adding a Mod / Accessory generates an auto-post valid for shared /posts with APPROVED status
        val targetVehicle = store.uiState.value.vehicles.first()
        store.addVehicleAccessory(
            vehicleId = targetVehicle.id,
            category = AccessoryCategory.PROTECTION_ARMOR,
            subCategory = "Crash Guards & Engine Bars",
            brand = "Zana",
            productName = "Crash Guard with Delrin Sliders",
            notes = "Installed before weekend ride",
            priceInr = 4899,
            postToFeed = true
        )
        assertEquals(initialPosts + 2, store.uiState.value.posts.size)
        val accPost = store.uiState.value.posts.first()
        val accSharedMap = com.example.firebase.SharedCommunityMappers.sharedPostToMap(uid, accPost)
        assertEquals(com.example.firebase.AdminBackendContract.STATUS_APPROVED, accSharedMap["moderationStatus"])
        assertEquals(uid, accSharedMap["userId"])
        assertTrue((accSharedMap["caption"] as String).contains("Crash Guard with Delrin Sliders"))
        assertTrue((accSharedMap["linkedRoute"] as String).startsWith("accessory_detail/${targetVehicle.id}/"))
    }

    @Test
    fun `v2415 gear post routes to complete gear post details for both owner and other riders`() {
        val store = RideCircleStore()
        store.saveGearItem(
            editingId = null,
            category = GearCategory.HELMET,
            name = "Apex Venom",
            brand = "Axor",
            size = "M",
            purchaseDate = "2026-11-28",
            expiryDate = "2031-11-28",
            condition = "Brand New",
            specsSummary = "ECE 22.06 • Dual Visor",
            photos = listOf("rc://gear_helmet_fullface", "rc://gear_helmet_adv"),
            storeName = "Bikenbiker BLR",
            storeWebsite = "https://bikenbiker.com",
            isOnlinePurchase = false
        )

        val newGearPost = store.uiState.value.posts.first()
        assertEquals("gear_post_detail/${newGearPost.id}", newGearPost.linkedRoute)
        assertTrue(newGearPost.linkedLabel.orEmpty().startsWith("View Gear •"))
        assertTrue(com.example.ui.screens.isGearFeedPost(newGearPost))

        // Owner resolves full matched GearItem including gallery, dates, store website, and specs
        val ownerDetails = com.example.ui.screens.GearPostDetailsResolver.resolve(
            post = newGearPost,
            gearList = store.uiState.value.gear,
            gearTaxonomy = store.uiState.value.gearTaxonomy
        )
        assertNotNull(ownerDetails.matchedGear)
        assertEquals("Axor", ownerDetails.brand)
        assertEquals("Apex Venom", ownerDetails.model)
        assertEquals("M", ownerDetails.size)
        assertEquals("Brand New", ownerDetails.condition)
        assertEquals("2026-11-28", ownerDetails.purchaseDate)
        assertEquals("2031-11-28", ownerDetails.expiryDate)
        assertEquals("Bikenbiker BLR", ownerDetails.storeName)
        assertEquals("https://bikenbiker.com", ownerDetails.storeWebsite)
        assertEquals(2, ownerDetails.photos.size)
        assertTrue(ownerDetails.specsTokens.any { it.contains("ECE 22.06", ignoreCase = true) })

        // Other rider (empty local gear vault) resolves complete details from caption + taxonomy
        val otherRiderDetails = com.example.ui.screens.GearPostDetailsResolver.resolve(
            post = newGearPost,
            gearList = emptyList(),
            gearTaxonomy = store.uiState.value.gearTaxonomy
        )
        assertNull(otherRiderDetails.matchedGear)
        assertEquals("Axor", otherRiderDetails.brand)
        assertEquals("Apex Venom", otherRiderDetails.model)
        assertEquals("Helmet", otherRiderDetails.categoryLabel)
        assertEquals("M", otherRiderDetails.size)
        assertEquals("Brand New", otherRiderDetails.condition)
        assertEquals("Bikenbiker BLR", otherRiderDetails.storeName)
        assertTrue(otherRiderDetails.specsTokens.any { it.contains("Dual Visor", ignoreCase = true) })

        // Legacy Firestore Gear post with linkedRoute="gear" & nested parentheses in condition
        val legacyPost = FeedPost(
            id = "p_legacy_gear",
            userId = "other_rider_uid",
            groupId = null,
            caption = "Added new intercom to my Gear Vault: Sena 50S Mesh Intercom (Size Universal, Mint (Harman Kardon)). Bought from Orion Motors.",
            location = "Bengaluru",
            imageUrl = "rc://gear_sena",
            createdAt = "2d ago",
            likesCount = 12,
            linkedRoute = "gear",
            linkedLabel = "Open Gear Vault"
        )
        assertTrue(com.example.ui.screens.isGearFeedPost(legacyPost))
        assertEquals("View Gear Details", com.example.ui.screens.effectiveFeedPostLinkedLabel(legacyPost))

        val legacyResolved = com.example.ui.screens.GearPostDetailsResolver.resolve(
            post = legacyPost,
            gearList = emptyList(),
            gearTaxonomy = store.uiState.value.gearTaxonomy
        )
        assertEquals("Sena", legacyResolved.brand)
        assertEquals("50S Mesh Intercom", legacyResolved.model)
        assertEquals("Intercom", legacyResolved.categoryLabel)
        assertEquals("Size Universal", legacyResolved.size)
        assertEquals("Mint (Harman Kardon)", legacyResolved.condition)
        assertEquals("Orion Motors", legacyResolved.storeName)
    }

    @Test
    fun `v2416 signed-in profile clears dummy bio and computes real totalKm rides states and streak`() {
        // 1. Legacy Arjun Menon mock bio, socials, and emergency contact are detected and scrubbed
        assertTrue(MockData.isLegacyMockBio(MockData.DEFAULT_MOCK_USER_BIO))
        assertFalse(MockData.isLegacyMockBio("Weekend ADV rider from Bengaluru"))
        assertTrue(MockData.isLegacyMockEmergencyContact(MockData.DEFAULT_MOCK_USER_EMERGENCY_CONTACT))
        val cleanedSocials = MockData.stripLegacyMockSocialLinks(
            mapOf(
                "instagram" to "https://instagram.com/arjun.rides.blr",
                "youtube" to "https://youtube.com/@myrealchannel"
            )
        )
        assertEquals(1, cleanedSocials.size)
        assertEquals("https://youtube.com/@myrealchannel", cleanedSocials["youtube"])

        // 2. After stripping mock data (real user mode with 0 real rides), bio & all stats are 0 / empty
        val store = RideCircleStore()
        store.setShowDemoData(false)
        val freshUser = store.uiState.value.currentUser
        assertEquals("", freshUser.bio)
        assertEquals("", freshUser.vehicleSummary)
        assertEquals(0, freshUser.totalKm)
        assertEquals(0, freshUser.ridesCount)
        assertEquals(0, freshUser.ridesLed)
        assertEquals(0, freshUser.statesCovered)
        assertEquals(0, freshUser.longestRideKm)
        assertEquals(0, freshUser.currentStreakWeeks)
        assertEquals(0, freshUser.followersCount)
        assertEquals(0, freshUser.followingCount)

        // 3. Adding a real bio, vehicle, multi-state ride, and travelogue updates stats accurately
        store.updateMyBio("Solo coastal and Western Ghats rider")
        store.saveVehicle(
            editingId = null,
            name = "My Tiger",
            make = "Triumph",
            model = "Tiger 900",
            year = 2025,
            type = VehicleType.BIKE,
            regNo = "KA-01-AB-1234",
            odometerKm = 2500,
            specs = "888cc Triple",
            modsText = "Crash Guard",
            serviceDueDate = "2027-02-01",
            nextServiceKm = 10000,
            insuranceExpiry = "2027-06-01",
            pucExpiry = "2027-03-01"
        )
        store.createRide(
            title = "Nilgiris Dawn Loop",
            route = "Bengaluru -> Mysuru -> Ooty",
            dateLabel = "2026-11-28",
            timeLabel = "05:30 AM",
            meetingPoint = "NICE Road Toll, Bengaluru",
            distanceKm = 285,
            groupId = "g_real_1",
            difficulty = RideDifficulty.MODERATE,
            ridingStyle = "Touring",
            costEstimateInr = 1500,
            waypoints = emptyList(),
            spotsLeft = 10
        )
        store.saveTravelogue(
            rideId = null,
            title = "Munnar Misty Hills",
            routeSummary = "Kochi -> Munnar -> Vagamon",
            totalKm = 340,
            days = listOf(
                TravelogueDay(1, "Climb to Munnar", "Kochi -> Munnar", "Great tea estate twisties", "rc://trav_1")
            ),
            isDraft = false
        )

        val activeUser = store.uiState.value.currentUser
        assertEquals("Solo coastal and Western Ghats rider", activeUser.bio)
        assertEquals("Triumph Tiger 900", activeUser.vehicleSummary)
        assertEquals(625, activeUser.totalKm)
        assertEquals(2, activeUser.ridesCount)
        assertEquals(1, activeUser.ridesLed)
        assertEquals(3, activeUser.statesCovered) // Karnataka, Tamil Nadu, Kerala
        assertEquals(340, activeUser.longestRideKm)
        assertTrue(activeUser.currentStreakWeeks >= 1)
    }

    @Test
    fun `v2_4_17 gear accessory and vehicle posts are classified as showcase posts and approved by default`() {
        val store = RideCircleStore()

        // 1. Add a Vehicle -> generates Vehicle showcase auto-post
        store.saveVehicle(
            editingId = null,
            name = "Apex 450",
            make = "Royal Enfield",
            model = "Himalayan 450",
            year = 2025,
            type = VehicleType.BIKE,
            regNo = "KA-01-XY-4500",
            odometerKm = 1200,
            specs = "452cc Sherpa",
            modsText = "",
            serviceDueDate = "2027-01-15",
            nextServiceKm = 5000,
            insuranceExpiry = "2027-06-15",
            pucExpiry = "2027-03-15"
        )
        val vehicle = store.uiState.value.vehicles.first()
        val vehiclePost = store.uiState.value.posts.first()
        assertTrue(vehiclePost.linkedRoute?.startsWith("vehicle_detail/") == true)
        assertTrue(com.example.firebase.SharedCommunityMappers.isAutoApprovedShowcasePost(vehiclePost))

        // 2. Add an Accessory/Mod on that Vehicle -> generates Accessory showcase auto-post
        store.addVehicleAccessory(
            vehicleId = vehicle.id,
            category = AccessoryCategory.LIGHTING_ELECTRICAL,
            subCategory = "Auxiliary Fog Lamps",
            brand = "Maddog",
            productName = "Scout X LED",
            notes = "Waterproof harness",
            priceInr = 7499,
            postToFeed = true
        )
        val accessoryPost = store.uiState.value.posts.first()
        assertTrue(accessoryPost.linkedRoute?.startsWith("accessory_detail/") == true)
        assertTrue(com.example.firebase.SharedCommunityMappers.isAutoApprovedShowcasePost(accessoryPost))

        // 3. Add a Riding Gear item -> generates Gear showcase auto-post
        store.saveGearItem(
            editingId = null,
            category = GearCategory.HELMET,
            name = "K6 S",
            brand = "AGV",
            size = "M",
            purchaseDate = "2026-11-29",
            expiryDate = "2031-11-29",
            condition = "Brand New",
            specsSummary = "ECE 22.06"
        )
        val gearPost = store.uiState.value.posts.first()
        assertTrue(gearPost.linkedRoute?.startsWith("gear_post_detail/") == true)
        assertTrue(com.example.firebase.SharedCommunityMappers.isAutoApprovedShowcasePost(gearPost))

        // 4. Shared Firestore payloads for ALL 3 showcase posts default to APPROVED with auto-approval metadata for any regular rider
        listOf(vehiclePost, accessoryPost, gearPost).forEach { post ->
            val payload = com.example.firebase.SharedCommunityMappers.sharedPostToMap("regular_rider_uid", post)
            assertEquals("APPROVED", payload["moderationStatus"])
            assertEquals("auto_approved", payload["moderatedBy"])
            assertEquals(com.example.firebase.SharedCommunityMappers.AUTO_APPROVED_SHOWCASE_NOTE, payload["moderationNote"])
            assertEquals(false, payload["isPinned"])
        }

        // 5. Legacy gear route is also recognized; regular general feed posts are not falsely tagged as showcase
        assertTrue(
            com.example.firebase.SharedCommunityMappers.isAutoApprovedShowcasePostRoute(
                linkedRoute = "gear",
                caption = "Added new helmet to my Gear Vault: Axor Apex."
            )
        )
        assertFalse(
            com.example.firebase.SharedCommunityMappers.isAutoApprovedShowcasePostRoute(
                linkedRoute = "event_detail/e1",
                caption = "Sunday breakfast meetup!"
            )
        )
    }

    @Test
    fun `v2_4_18 multi-user feed merges strictly newest-first preserves like and save flags and stamps updatedAtMillis on showcase posts`() {
        val mockPost = FeedPost(
            id = "p_mock_1",
            userId = "r2",
            groupId = null,
            caption = "Sample community ride post",
            location = "Nandi Hills",
            imageUrl = "rc://post_1",
            createdAt = "2d ago",
            likesCount = 12,
            updatedAtMillis = 0L
        )
        val myOlderPost = FeedPost(
            id = "p_mine_old",
            userId = "u_me",
            groupId = null,
            caption = "My older helmet post",
            location = "Bengaluru",
            imageUrl = "rc://gear_helmet_adv",
            createdAt = "Yesterday",
            likesCount = 3,
            isLiked = true,
            isSaved = true,
            linkedRoute = "gear_post_detail/p_mine_old",
            linkedLabel = "View Gear",
            updatedAtMillis = 1_700_000_000_000L
        )
        val otherRiderNewerGearPost = FeedPost(
            id = "p_other_gear",
            userId = "u_other_1",
            groupId = null,
            caption = "Added new jacket to my Gear Vault: Rynox Tornado Pro 4.",
            location = "Mysuru",
            imageUrl = "rc://gear_jacket_adv",
            createdAt = "Just now",
            likesCount = 5,
            isLiked = false,
            isSaved = false,
            linkedRoute = "gear_post_detail/p_other_gear",
            linkedLabel = "View Gear • Rynox Tornado Pro 4",
            updatedAtMillis = 1_700_000_500_000L
        )
        val otherRiderNewestVehiclePost = FeedPost(
            id = "p_other_veh",
            userId = "u_other_2",
            groupId = null,
            caption = "Added a new 2026 Triumph Tiger 900 to my Garage!",
            location = "Hyderabad",
            imageUrl = "rc://veh_himalayan",
            createdAt = "Just now",
            likesCount = 9,
            linkedRoute = "vehicle_detail/v_tiger",
            linkedLabel = "View in Garage • Tiger 900",
            updatedAtMillis = 1_700_000_900_000L
        )

        // 1. Shared snapshot arrives with other riders' newer posts and resets isLiked/isSaved=false on shared docs
        val sharedSnapshot = listOf(
            myOlderPost.copy(isLiked = false, isSaved = false, likesCount = 4),
            otherRiderNewerGearPost,
            otherRiderNewestVehiclePost
        )
        val mergedAfterShared = com.example.store.CloudSyncCoordinator.mergeAndSortFeedPosts(
            existing = listOf(myOlderPost, mockPost),
            incoming = sharedSnapshot,
            preserveExistingEngagement = true
        )

        // Strict newest-first across ALL riders, followed by undated mock posts
        assertEquals(
            listOf("p_other_veh", "p_other_gear", "p_mine_old", "p_mock_1"),
            mergedAfterShared.map { it.id }
        )
        // Engagement flags preserved while cloud likesCount updates
        val mergedMine = mergedAfterShared.first { it.id == "p_mine_old" }
        assertTrue(mergedMine.isLiked)
        assertTrue(mergedMine.isSaved)
        assertEquals(4, mergedMine.likesCount)

        // 2. When private /users/{uid}/posts snapshot arrives later, own older post does NOT jump above other riders' newer posts
        val mergedAfterPrivate = com.example.store.CloudSyncCoordinator.mergeAndSortFeedPosts(
            existing = mergedAfterShared,
            incoming = listOf(myOlderPost.copy(likesCount = 3)),
            preserveSharedSocialCounts = true
        )
        assertEquals(
            listOf("p_other_veh", "p_other_gear", "p_mine_old", "p_mock_1"),
            mergedAfterPrivate.map { it.id }
        )
        assertEquals(4, mergedAfterPrivate.first { it.id == "p_mine_old" }.likesCount)

        // 3. Newly created Vehicle, Accessory/Mod, and Gear posts in RideCircleStore carry non-zero updatedAtMillis
        val store = RideCircleStore()
        store.saveVehicle(
            editingId = null,
            name = "Rally 450",
            make = "Royal Enfield",
            model = "Himalayan 450",
            year = 2026,
            type = VehicleType.BIKE,
            regNo = "KA-01-ZZ-4501",
            odometerKm = 500,
            specs = "452cc",
            modsText = "",
            serviceDueDate = "2027-01-01",
            nextServiceKm = 5000,
            insuranceExpiry = "2027-06-01",
            pucExpiry = "2027-03-01"
        )
        val vehPost = store.uiState.value.posts.first()
        assertTrue(vehPost.updatedAtMillis > 0L)

        val vehicleId = store.uiState.value.vehicles.first().id
        store.addVehicleAccessory(
            vehicleId = vehicleId,
            category = AccessoryCategory.LIGHTING_ELECTRICAL,
            subCategory = "Auxiliary Fog Lamps",
            brand = "Maddog",
            productName = "Alpha LED",
            notes = "Bright",
            priceInr = 8999,
            postToFeed = true
        )
        val accPost = store.uiState.value.posts.first()
        assertTrue(accPost.updatedAtMillis >= vehPost.updatedAtMillis)

        store.saveGearItem(
            editingId = null,
            category = GearCategory.JACKET,
            name = "Air GT 4",
            brand = "Rynox",
            size = "L",
            purchaseDate = "2026-11-30",
            expiryDate = "2030-11-30",
            condition = "Brand New",
            specsSummary = "CE Level 2"
        )
        val gearPost = store.uiState.value.posts.first()
        assertTrue(gearPost.updatedAtMillis >= accPost.updatedAtMillis)
    }

    @Test
    fun `v2_4_19 shared accessory and vehicle post detail fallbacks resolve other riders posts and Public Garage Visibility hides showcase posts for everyone when OFF`() {
        val store = RideCircleStore()

        // 1. Resolve another rider's Accessory/Mod post even when their vehicle is NOT in local state.vehicles
        val otherRiderAccessoryPost = FeedPost(
            id = "p_other_acc_99",
            userId = "other_rider_uid",
            groupId = null,
            caption = "Installed new Lighting & Electrical accessory on Kamet 450: Maddog Scout X (Auxiliary Fog Lamps). Sourced from Orion Motors Bengaluru. • Waterproof relay harness",
            location = "Bengaluru",
            imageUrl = "rc://veh_himalayan",
            createdAt = "1h ago",
            likesCount = 7,
            linkedRoute = "accessory_detail/foreign_veh_99/foreign_acc_99",
            linkedLabel = "View Accessory • Maddog Scout X",
            updatedAtMillis = System.currentTimeMillis()
        )
        assertTrue(com.example.ui.screens.isAccessoryFeedPost(otherRiderAccessoryPost))
        val accDetails = com.example.ui.screens.resolveAccessoryPostDetails(otherRiderAccessoryPost, store.uiState.value)
        assertNull(accDetails.matchedVehicle)
        assertNull(accDetails.matchedAccessory)
        assertEquals("Maddog Scout X", accDetails.title)
        assertEquals("Maddog", accDetails.brand)
        assertEquals("Scout X", accDetails.productName)
        assertEquals("Auxiliary Fog Lamps", accDetails.subCategory)
        assertEquals("Kamet 450", accDetails.vehicleName)
        assertEquals("Orion Motors Bengaluru", accDetails.storeName)
        assertEquals("Waterproof relay harness", accDetails.notes)
        assertTrue(accDetails.photos.contains("rc://veh_himalayan"))

        // 2. Resolve another rider's Vehicle post even when their vehicle is NOT in local state.vehicles
        val otherRiderVehiclePost = FeedPost(
            id = "p_other_veh_99",
            userId = "other_rider_uid",
            groupId = null,
            caption = "Added a pre-owned 2025 Royal Enfield Himalayan 450 (Sherpa Kamet) to my Garage! From Teknik Motors Indiranagar • 452cc liquid-cooled",
            location = "Bengaluru",
            imageUrl = "rc://veh_himalayan",
            createdAt = "2h ago",
            likesCount = 12,
            linkedRoute = "vehicle_detail/foreign_veh_99",
            linkedLabel = "View in Garage • Sherpa Kamet",
            updatedAtMillis = System.currentTimeMillis()
        )
        assertTrue(com.example.ui.screens.isVehicleFeedPost(otherRiderVehiclePost))
        val vehDetails = com.example.ui.screens.resolveVehiclePostDetails(otherRiderVehiclePost, store.uiState.value)
        assertNull(vehDetails.matchedVehicle)
        assertEquals("Sherpa Kamet", vehDetails.title)
        assertEquals("Royal Enfield", vehDetails.make)
        assertEquals("Himalayan 450", vehDetails.model)
        assertEquals(2025, vehDetails.year)
        assertTrue(vehDetails.isPreOwned)
        assertEquals("Teknik Motors Indiranagar", vehDetails.showroomName)
        assertEquals("452cc liquid-cooled", vehDetails.specs)

        // 3. Public Garage Visibility is ON by default (privateGarage == false)
        assertFalse(store.uiState.value.settings.privateGarage)
        assertTrue(store.uiState.value.isPublicGarageVisibleFor(store.uiState.value.currentUserId))

        // Create own Vehicle, Accessory/Mod, Gear, and regular Ride posts
        store.saveVehicle(
            editingId = null,
            name = "Duke 390",
            make = "KTM",
            model = "390 Duke",
            year = 2025,
            type = VehicleType.BIKE,
            regNo = "KA-01-DK-0390",
            odometerKm = 1200,
            specs = "399cc",
            modsText = "",
            serviceDueDate = "2027-01-01",
            nextServiceKm = 7500,
            insuranceExpiry = "2027-06-01",
            pucExpiry = "2027-03-01"
        )
        val vehPost = store.uiState.value.posts.first()
        val vehicleId = store.uiState.value.vehicles.first().id
        store.addVehicleAccessory(
            vehicleId = vehicleId,
            category = AccessoryCategory.PROTECTION_ARMOR,
            subCategory = "Crash Guards",
            brand = "Zana",
            productName = "Engine Guard",
            notes = "Heavy duty",
            priceInr = 4500,
            postToFeed = true
        )
        val accPost = store.uiState.value.posts.first()
        store.saveGearItem(
            editingId = null,
            category = GearCategory.GLOVES,
            name = "Tornado Pro",
            brand = "Rynox",
            size = "L",
            purchaseDate = "2026-12-01",
            expiryDate = "2029-12-01",
            condition = "Brand New",
            specsSummary = "Knox SPS"
        )
        val gearPost = store.uiState.value.posts.first()
        store.createPost(
            caption = "Dawn ride to Lepakshi!",
            location = "Lepakshi",
            imageSeed = "lepakshi_ride",
            groupId = null
        )
        val regularRidePost = store.uiState.value.posts.first()

        // While Public Garage Visibility is ON, all 4 posts are visible
        assertTrue(store.uiState.value.isPostVisibleInFeed(vehPost))
        assertTrue(store.uiState.value.isPostVisibleInFeed(accPost))
        assertTrue(store.uiState.value.isPostVisibleInFeed(gearPost))
        assertTrue(store.uiState.value.isPostVisibleInFeed(regularRidePost))

        // 4. Turn Public Garage Visibility OFF -> Garage, Accessory, and Gear posts are hidden for NO ONE (even the owner!), while regular ride post stays visible
        store.updateSettings { it.copy(privateGarage = true) }
        assertFalse(store.uiState.value.isPublicGarageVisibleFor(store.uiState.value.currentUserId))
        assertFalse(store.uiState.value.isPostVisibleInFeed(vehPost))
        assertFalse(store.uiState.value.isPostVisibleInFeed(accPost))
        assertFalse(store.uiState.value.isPostVisibleInFeed(gearPost))
        assertTrue(store.uiState.value.isPostVisibleInFeed(regularRidePost))

        // 5. Turn Public Garage Visibility back ON -> all 3 showcase posts immediately reappear
        store.updateSettings { it.copy(privateGarage = false) }
        assertTrue(store.uiState.value.isPublicGarageVisibleFor(store.uiState.value.currentUserId))
        assertTrue(store.uiState.value.isPostVisibleInFeed(vehPost))
        assertTrue(store.uiState.value.isPostVisibleInFeed(accPost))
        assertTrue(store.uiState.value.isPostVisibleInFeed(gearPost))
        assertTrue(store.uiState.value.isPostVisibleInFeed(regularRidePost))

        // 6. Another rider with privateGarage = true has their showcase posts hidden while their regular posts stay visible
        val privateOtherRider = store.uiState.value.riders.first { it.id != store.uiState.value.currentUserId }
        val privateOtherState = store.uiState.value.copy(
            riders = store.uiState.value.riders.map { r ->
                if (r.id == privateOtherRider.id) r.copy(privateGarage = true) else r
            }
        )
        assertFalse(privateOtherState.isPostVisibleInFeed(otherRiderAccessoryPost.copy(userId = privateOtherRider.id)))
        assertFalse(privateOtherState.isPostVisibleInFeed(otherRiderVehiclePost.copy(userId = privateOtherRider.id)))
        assertTrue(privateOtherState.isPostVisibleInFeed(regularRidePost.copy(userId = privateOtherRider.id)))
    }

    @Test
    fun v2_4_20_approvedEventsDisplayInPostsWithUploadedPhotosAndTime() {
        val store = RideCircleStore()
        val uploadedPhotos = listOf(
            "https://example.com/events/coorg_cover.jpg",
            "https://example.com/events/coorg_route.jpg"
        )

        // 1. Creating an event with uploaded images + selected time populates RideEvent & FeedPost
        store.createEvent(
            title = "Coorg Dawn Rally",
            type = EventType.RALLY,
            venue = "Nice Road Toll Plaza",
            city = "Bengaluru",
            dateLabel = "Sun, 20 Dec 2026",
            feeInr = 499,
            capacity = 120,
            description = "Curated coffee run through Coorg twisties.",
            timeLabel = "06:30 AM",
            photos = uploadedPhotos
        )

        val createdEvent = store.uiState.value.events.first()
        assertEquals("https://example.com/events/coorg_cover.jpg", createdEvent.coverImage)
        assertEquals(uploadedPhotos, createdEvent.photos)
        assertEquals("06:30 AM", createdEvent.schedule.first().time)

        val createdPost = store.uiState.value.posts.first()
        assertEquals("event_detail/${createdEvent.id}", createdPost.linkedRoute)
        assertEquals("https://example.com/events/coorg_cover.jpg", createdPost.imageUrl)
        assertTrue(createdPost.caption.contains("06:30 AM"))

        // 2. Approved event synced from Firestore /events with NO matching post in /posts yet -> immediately synthesized into Posts
        val adminApprovedEvent = RideEvent(
            id = "evt_admin_approved_99",
            title = "Track Day at MMRT",
            type = EventType.TRACK_DAY,
            venue = "Madras International Circuit",
            city = "Chennai",
            dateLabel = "Sat, 26 Dec 2026",
            feeInr = 3500,
            capacity = 60,
            attendeeIds = listOf("organiser_uid"),
            organiserId = "organiser_uid",
            coverImage = "https://example.com/events/mmrt_cover.jpg",
            description = "Open track session with marshals.",
            schedule = listOf(EventScheduleItem("07:30 AM", "Briefing")),
            photos = listOf("https://example.com/events/mmrt_cover.jpg"),
            updatedAtMillis = System.currentTimeMillis() + 5000L
        )

        val reconciled = com.example.store.CloudSyncCoordinator.reconcileApprovedEventPosts(
            posts = store.uiState.value.posts,
            approvedEvents = listOf(adminApprovedEvent)
        )
        val matchedEventPosts = reconciled.filter { it.linkedRoute == "event_detail/evt_admin_approved_99" }
        assertEquals(1, matchedEventPosts.size)
        assertEquals("https://example.com/events/mmrt_cover.jpg", matchedEventPosts.first().imageUrl)
        assertTrue(matchedEventPosts.first().caption.contains("Track Day at MMRT"))
        assertTrue(matchedEventPosts.first().caption.contains("07:30 AM"))

        // 3. Re-reconciling does NOT create duplicates and upgrades placeholder image to real uploaded cover
        val placeholderExisting = matchedEventPosts.first().copy(imageUrl = "rc://event/track_day_mmrt")
        val upgraded = com.example.store.CloudSyncCoordinator.reconcileApprovedEventPosts(
            posts = listOf(placeholderExisting),
            approvedEvents = listOf(adminApprovedEvent)
        )
        assertEquals(1, upgraded.count { it.linkedRoute == "event_detail/evt_admin_approved_99" })
        assertEquals("https://example.com/events/mmrt_cover.jpg", upgraded.first().imageUrl)

        // 4. Removing/unapproving an event removes its synthesized post
        val afterRemoval = com.example.store.CloudSyncCoordinator.reconcileApprovedEventPosts(
            posts = reconciled,
            approvedEvents = emptyList(),
            removedEventIds = setOf("evt_admin_approved_99")
        )
        assertTrue(afterRemoval.none { it.linkedRoute == "event_detail/evt_admin_approved_99" })
    }
}








