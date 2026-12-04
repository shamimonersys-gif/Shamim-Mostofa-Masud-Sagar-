package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ServerCompany(
    val companyId: Int,
    val code: String,
    val name: String,
)

data class ServerLocation(
    val value: String,
    val name: String,
    val isSelected: Boolean,
)

data class ServerAuthSuccess(
    val webBaseUrl: String,
    val serviceBasePath: String,
    val accessToken: String,
    val companyName: String,
    val locationName: String,
    val username: String,
)

class OnerServerApiClient(
    private val client: OkHttpClient = defaultClient(),
) {

    suspend fun discoverServiceBasePath(webBaseUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanBase = webBaseUrl.trimEnd('/')
            val myAppUrl = "$cleanBase/Scripts/myApp.js"
            val request = Request.Builder().url(myAppUrl).get().build()
            client.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val regex = Regex("""serviceBasePath['"]\s*,\s*['"]([^'"]+)['"]""")
                    val match = regex.find(body)
                    if (match != null) {
                        return@runCatching match.groupValues[1].trimEnd('/')
                    }
                }
            }
            // Fallback: check root URL reachability
            val rootReq = Request.Builder().url(webBaseUrl).get().build()
            client.newCall(rootReq).execute().use { rootResp ->
                if (!rootResp.isSuccessful && rootResp.code !in 300..399) {
                    throw IOException("HTTP ${rootResp.code}")
                }
            }
            cleanBase
        }
    }

    suspend fun fetchCompanies(serviceBasePath: String): Result<List<ServerCompany>> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${serviceBasePath.trimEnd('/')}/api/S0001"
            val request = Request.Builder().url(url).get().build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException("কোম্পানি তালিকা লোড করা যায়নি (HTTP ${response.code})")
                }
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val id = obj.optInt("CompanyId", -1)
                        val name = obj.optString("Name", "").trim()
                        val code = obj.optString("Code", "").trim()
                        if (id >= 0 && name.isNotEmpty()) {
                            add(ServerCompany(companyId = id, code = code, name = name))
                        }
                    }
                }
            }
        }
    }

    suspend fun fetchLocations(serviceBasePath: String, companyId: Int): Result<List<ServerLocation>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "${serviceBasePath.trimEnd('/')}/api/S0002?companyId=$companyId"
                val request = Request.Builder().url(url).get().build()
                client.newCall(request).execute().use { response ->
                    val raw = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw IOException("লোকেশন তালিকা লোড করা যায়নি (HTTP ${response.code})")
                    }
                    val arr = JSONArray(raw)
                    buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.optJSONObject(i) ?: continue
                            val value = obj.optString("Value", "").trim()
                            val item = obj.optString("Item", "").trim()
                            val isSelected = obj.optBoolean("IsSelected", false)
                            if (value.isNotEmpty() && item.isNotEmpty()) {
                                add(ServerLocation(value = value, name = item, isSelected = isSelected))
                            }
                        }
                    }
                }
            }
        }

    suspend fun login(
        webBaseUrl: String,
        serviceBasePath: String,
        company: ServerCompany?,
        location: ServerLocation?,
        username: String,
        password: String,
    ): Result<ServerAuthSuccess> = withContext(Dispatchers.IO) {
        runCatching {
            val formBody = FormBody.Builder()
                .add("username", username.trim())
                .add("password", password)
                .add("companyId", company?.companyId?.toString() ?: "")
                .add("locationId", location?.value ?: "")
                .add("grant_type", "password")
                .build()

            val tokenUrl = "${serviceBasePath.trimEnd('/')}/token"
            val request = Request.Builder()
                .url(tokenUrl)
                .post(formBody)
                .build()

            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val errorMsg = runCatching {
                        JSONObject(raw).optString("error_description")
                    }.getOrNull().orEmpty().ifBlank {
                        "লগইন ব্যর্থ হয়েছে (HTTP ${response.code})। Username বা Password যাচাই করুন।"
                    }
                    throw IllegalStateException(errorMsg)
                }

                val json = JSONObject(raw)
                val accessToken = json.optString("access_token", "")
                if (accessToken.isBlank()) {
                    throw IllegalStateException("সার্ভার থেকে Access Token পাওয়া যায়নি।")
                }

                ServerAuthSuccess(
                    webBaseUrl = webBaseUrl.trimEnd('/'),
                    serviceBasePath = serviceBasePath.trimEnd('/'),
                    accessToken = accessToken,
                    companyName = company?.name ?: "Oner ERP Suite",
                    locationName = location?.name ?: "Head Office",
                    username = username.trim(),
                )
            }
        }
    }

    companion object {
        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
}
