package com.kicklite.presentation.player.components

/** Kick badge artwork (CDN files listed on combinedchat.com/kick-badges). */
object KickBadgeCatalog {
    private const val CDN = "https://ext.cdn.kick.com/chat/badges/"

    private val LEVELS = listOf(
        "1_17be7ee9-9ede-4f58-b6da-a2e1e4b1e56a",
        "2_766cec66-12c9-421d-afaa-9bbdbd4ed714",
        "3_59e3744a-6392-4f99-ad6a-804b7336d546",
        "4_f84754ee-17ab-49dc-ac78-734e429d7291",
        "5_62167108-f245-406a-9ff6-284bf314c535",
        "6_3a05b0c9-55bd-4719-9589-a7a27859e84b",
        "7_bce852c7-f8c0-43e9-bba1-5ae987199625",
        "8_47c056a6-e00e-41dd-a540-df0e10f98329",
        "9_4ae06e2e-2c0b-4047-be31-78d7ed0a8724",
        "10_804bf82a-c167-4184-a613-dfeb5f8bd1f0",
        "11_cc84e9ce-84df-4b5f-a92d-9e831ab347a5",
        "12_68faed31-5665-40e5-8f8d-0d3a42d8bf5f",
        "13_984e9f19-a4b7-44e2-8a39-3b240abeddc9",
        "14_eb93114d-ac72-4b51-b804-d77545652208",
        "15_61050dae-2221-4500-aca7-0d3793fe98e0",
        "16_d3bd37f4-2442-43cb-99b8-eeaec77d1e61",
        "17_085f1f8f-b158-4213-a1d0-ccc06d98b422",
        "18_cd2f7f82-87c8-418b-8758-93789e5d1a14",
        "19_5d6341dc-feee-4a6d-becd-1f9cdef30a53",
        "20_8778162c-8b1f-4b3a-88fe-4dbddb629d16",
        "21_45650ac2-eab5-4ec8-a295-a939b4ef9f0f",
        "22_f0dcac43-ed99-482b-a0ff-d9048b25475d",
        "23_9d2886b2-cddf-410f-9af5-424c72d7d4a9",
        "24_0aa9e9ff-8f0c-42cd-9d95-09b4800348ee",
        "25_f055d38e-8e80-4a99-8419-467bad3eb1ab",
        "26_963742d0-50b9-4a94-a723-d022ed87e50e",
        "27_16ee146e-5d16-4b52-8322-01208e28e5fb",
        "28_2a14f4f6-7793-431b-8ffc-79f045c425fc",
        "29_36298231-50cc-41fa-b3e6-5401d216386d",
        "30_019f35ce-4729-789b-8883-af0ad1702318",
        "31_019f35ce-472a-74da-b3bc-69e3f2363639",
        "32_019f35ce-472a-79f1-b4cb-a5642144c710",
        "33_019f35ce-472b-7d58-83fa-2675b04a99bc",
        "34_019f35ce-472b-7c85-b482-8e7b7ed343b1",
        "35_019f35ce-472b-7696-9b84-ad0c5488a4e4",
        "36_019f35ce-472c-788f-b36a-dbedaa04d6c5",
        "37_019f35ce-472c-749c-8e50-5f53afb1de7b",
        "38_019f35ce-472d-7f0e-8f57-85ad80d14680",
        "39_019f35ce-472d-7926-bc7d-bd31729b18bb",
        "40_b719135d-a9a8-4994-8f51-a7cce555c41c",
        "41_77a3469a-f50f-4fcc-9e6f-634c5b6d1854",
        "42_226c6c94-f3c1-476a-80b5-f58e5e656a47",
        "43_385f1c39-bfd7-4f12-ba32-9cd8d7f7360d",
        "44_8c25d1e2-7f6b-45a6-8b37-87243e6f90b6",
        "45_82077115-61cb-4b5d-b036-31f13b96cfeb",
        "46_1629c3f5-cd67-4189-a508-be557265254d",
        "47_e248e5f0-25ec-4383-ac78-deb394b6111a",
        "48_1bb061b0-08bb-41fd-94f0-d88c151f164f",
        "49_a7fd0a08-7bf4-49a9-bc94-5d0e7a8d5c8f",
        "50_b83d144a-3f6f-4bbe-a50c-80aebc21420b",
        "51_e5f3239c-b268-48b9-8ce9-3a270fc07b91",
        "52_72872aa8-77d8-4688-a9d1-a68fb7b27feb",
        "53_5ab08f1d-5e24-4824-a4db-10ebb0af392d",
        "54_29009a6a-53b8-42ab-acae-9ff8df811110",
        "55_285f841d-6df5-443e-a9f7-bbaab31306e3",
        "56_6ec7fb59-2d91-40f4-886a-c2d540cb6d65",
        "57_ddc069ae-a702-456d-8f1b-7c737c6abf8a",
        "58_ca405a2b-b440-425c-9260-73d00559105a",
        "59_22f7a789-50e3-4d5c-8f3e-6bc318c89cb6",
        "60_019f35ce-472e-76eb-996c-0fe1ae7db948",
        "61_019f35ce-472e-7776-a211-3be71da4657d",
        "62_019f35ce-472f-7a55-82a2-7aff0f08194c",
        "63_019f35ce-472f-7242-8c5d-51b133dd2307",
        "64_019f35ce-4730-7012-a478-b79eabbe6a86",
        "65_019f35ce-4730-7024-bec7-e046b6cf9a95",
        "66_019f35ce-4731-70cf-99e4-3abfea77f245",
        "67_019f35ce-4731-7fff-ae64-7042d94c1028",
        "68_019f35ce-4731-7df2-a004-ddf4b0b81f60",
        "69_019f35ce-4732-7331-8953-399420fdea28",
        "70_04f19da3-a961-4024-89b0-5fc04519a3d5",
        "71_5e90ca6c-8c8b-4d59-93f9-45ff9af83a39",
        "72_35f7d57e-3033-47fd-8b48-6c90dd59fed2",
        "73_e62bbe2b-8294-4841-bad1-67a6a158fe8b",
        "74_e46d0ad3-5999-4422-b916-6752e787380a",
        "75_759af3ee-40e1-4970-aeae-9794eed0d802",
        "76_1465b2ca-f261-43c1-ae51-b6466dbfd955",
        "77_06ed1569-a6fc-433b-99f0-01521ae96c91",
    )

    private val COLLECTIBLES = mapOf(
        "dedsafionutria" to "DEDsafioNutria_01a0cbff-5134-75df-9dd4-8b073e36da21",
        "earlyfollower" to "early_follower_8c1abb5b-c712-4777-8aa7-ccfe2ae40163",
        "flyby" to "Flyby_019f591a-e1bb-7a1a-be0a-97d8d1ae1a91",
        "ghost" to "Ghost_b3f35326-9908-409c-9e8c-13e35ca8ace1",
        "goat" to "GOAT_019f591b-30ae-7285-8377-293e708a5e30",
        "goldenk" to "GoldenK_019f591b-0a69-712f-836d-8cc8962acd0c",
        "gtawheel" to "GTAWheel_c5129c59-3df1-4c5c-84c9-23ddaee4969d",
        "kickfounder22" to "kick_founder22_2a2d3875-276e-4d87-ab63-d7578d2e10c0",
        "kickwhale" to "kick_whale_e2388e11-5aa1-4de3-844a-aa14826cba5d",
        "pioneer" to "Pioneer_251fe657-fdc7-4fea-bcd4-33e4df5701a8",
        "rsagsblade" to "rs_ags_blade_26f41c3c-aa8e-45da-af95-7c20633cd010",
        "sunsetk" to "SunsetK_4ab04125-e435-4e8a-a322-9400c8803491",
        "unikorn" to "Unikorn_019f123f-0684-7f62-8c5a-fe2b9f14a38a",
        "worldofwarcraftforeverbeta" to "WorldofWarcraftForeverBeta_c4ae6085-8ec5-4905-bca5-23c56b9787d8",
        "kicksgifter" to "https://content.kick.com/public/chat/badges/01a19acc-e15c-7ab9-aed2-89d5469a08d1.png"
    )

    /** Role badges drawn by Combined Chat (SVG). Used when the payload carries no image of its own. */
    private val ROLES = setOf(
        "founder", "og", "vip", "subscriber", "sub_gifter", "moderator", "broadcaster",
        "verified", "staff", "sidekick", "bot"
    )

    fun levelUrl(level: Int): String? = LEVELS.getOrNull(level - 1)?.let { "$CDN$it.png" }

    /** File names written by scripts/fetch_badges.sh into assets/badges/. */
    fun levelAsset(level: Int): String? = if (level in 1..LEVELS.size) "level_$level.png" else null

    fun collectibleAsset(type: String): String? {
        val n = norm(type)
        if (n.length < 4) return null
        val key = COLLECTIBLES.keys.firstOrNull { it == n } ?: COLLECTIBLES.keys.firstOrNull { n.contains(it) || it.contains(n) }
        return key?.let { "$it.png" }
    }

    private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    fun collectibleUrl(type: String): String? {
        val n = norm(type)
        if (n.length < 4) return null
        val key = COLLECTIBLES.keys.firstOrNull { it == n } ?: COLLECTIBLES.keys.firstOrNull { n.contains(it) || it.contains(n) }
            ?: return null
        val v = COLLECTIBLES.getValue(key)
        return if (v.startsWith("http")) v else "$CDN$v.png"
    }

    fun roleUrl(role: String): String? =
        if (role in ROLES) "https://combinedchat.com/static/badges/kick/$role.svg" else null

    /** Maps whatever Kick sends (mod, Moderator, sub_gifter, subgifter25 …) to a role key. */
    fun normalizeRole(raw: String): String {
        val n = raw.lowercase().replace('-', '_').replace(' ', '_')
        return when {
            n == "mod" || n == "moderator" || n.contains("moderator") -> "moderator"
            n.startsWith("subgifter") || n.startsWith("sub_gifter") || n == "gifter" || n == "top_gifter" -> "sub_gifter"
            n == "kick_founder" -> "founder"
            n == "owner" || n == "streamer" -> "broadcaster"
            n.contains("subscriber") || n == "sub" -> "subscriber"
            else -> n
        }
    }
}
