package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

// --- Open-Meteo Real-Time Atmospheric Forecast API ---

data class OpenMeteoResponse(
    val latitude: Double?,
    val longitude: Double?,
    val current: OpenMeteoCurrent?,
    val hourly: OpenMeteoHourly?,
    val daily: OpenMeteoDaily?
)

data class OpenMeteoCurrent(
    val time: String?,
    @Json(name = "temperature_2m") val temperature2m: Double?,
    @Json(name = "relative_humidity_2m") val relativeHumidity2m: Int?,
    @Json(name = "apparent_temperature") val apparentTemperature: Double?,
    @Json(name = "is_day") val isDay: Int?,
    val precipitation: Double?,
    @Json(name = "weather_code") val weatherCode: Int?,
    @Json(name = "cloud_cover") val cloudCover: Int?,
    @Json(name = "pressure_msl") val pressureMsl: Double?,
    @Json(name = "wind_speed_10m") val windSpeed10m: Double?,
    @Json(name = "wind_direction_10m") val windDirection10m: Int?,
    @Json(name = "wind_gusts_10m") val windGusts10m: Double?
)

data class OpenMeteoHourly(
    val time: List<String>?,
    @Json(name = "temperature_2m") val temperature2m: List<Double>?,
    @Json(name = "dew_point_2m") val dewPoint2m: List<Double>?,
    @Json(name = "precipitation_probability") val precipitationProbability: List<Int>?,
    @Json(name = "weather_code") val weatherCode: List<Int>?,
    @Json(name = "pressure_msl") val pressureMsl: List<Double>?,
    val visibility: List<Double>?,
    @Json(name = "wind_speed_10m") val windSpeed10m: List<Double>?,
    val cape: List<Double>?
)

data class OpenMeteoDaily(
    val time: List<String>?,
    @Json(name = "weather_code") val weatherCode: List<Int>?,
    @Json(name = "temperature_2m_max") val temperature2mMax: List<Double>?,
    @Json(name = "temperature_2m_min") val temperature2mMin: List<Double>?,
    @Json(name = "precipitation_probability_max") val precipitationProbabilityMax: List<Int>?,
    @Json(name = "wind_speed_10m_max") val windSpeed10mMax: List<Double>?
)

interface OpenMeteoService {
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,cloud_cover,pressure_msl,wind_speed_10m,wind_direction_10m,wind_gusts_10m",
        @Query("hourly") hourly: String = "temperature_2m,dew_point_2m,precipitation_probability,weather_code,pressure_msl,visibility,wind_speed_10m,cape",
        @Query("daily") daily: String = "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,wind_speed_10m_max",
        @Query("temperature_unit") tempUnit: String = "fahrenheit",
        @Query("wind_speed_unit") windUnit: String = "mph",
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 5
    ): OpenMeteoResponse
}

// --- Open-Meteo Geocoding Search API ---

data class GeocodingResponse(
    val results: List<GeocodingItem>?
)

data class GeocodingItem(
    val name: String?,
    val admin1: String?,
    val country: String?,
    val latitude: Double?,
    val longitude: Double?
)

interface GeocodingService {
    @GET("v1/search")
    suspend fun searchCity(
        @Query("name") query: String,
        @Query("count") count: Int = 8,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): GeocodingResponse
}

// --- NOAA / National Weather Service API (Raw GeoJSON ResponseBody for polymorphic Polygon/MultiPolygon safety) ---

interface NwsWeatherService {
    @GET("points/{lat},{lon}")
    suspend fun getPointMetadata(
        @Path("lat") lat: String,
        @Path("lon") lon: String
    ): ResponseBody

    @GET("alerts/active")
    suspend fun getLocalAlerts(
        @Query("point") point: String
    ): ResponseBody

    @GET("alerts/active")
    suspend fun getNationalSevereAlerts(
        @Query("status") status: String = "actual",
        @Query("severity") severity: String = "Extreme,Severe",
        @Query("limit") limit: Int = 60
    ): ResponseBody
}

// --- RainViewer Animated Doppler Radar & Global IR Satellite API ---

data class RainViewerMapsResponse(
    val host: String?,
    val radar: RainViewerRadarBlock?,
    val satellite: RainViewerSatelliteBlock?
)

data class RainViewerRadarBlock(
    val past: List<RainViewerFrameDto>?,
    val nowcast: List<RainViewerFrameDto>?
)

data class RainViewerSatelliteBlock(
    val infrared: List<RainViewerFrameDto>?
)

data class RainViewerFrameDto(
    val time: Long?,
    val path: String?
)

interface RainViewerService {
    @GET("public/weather-maps.json")
    suspend fun getWeatherMaps(): RainViewerMapsResponse
}

object WeatherNetworkClient {
    private const val NWS_USER_AGENT = "(STRMCHSR Meteorology Tracker Android, contact@strmchsr.app)"

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", NWS_USER_AGENT)
                .header("Accept", "application/geo+json, application/json")
                .build()
            chain.proceed(request)
        }
        .build()

    val tileOkHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", NWS_USER_AGENT)
                .build()
            chain.proceed(request)
        }
        .build()

    val openMeteo: OpenMeteoService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(OpenMeteoService::class.java)
    }

    val geocoding: GeocodingService by lazy {
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(GeocodingService::class.java)
    }

    val nws: NwsWeatherService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.weather.gov/")
            .client(okHttpClient)
            .build()
            .create(NwsWeatherService::class.java)
    }

    val rainViewer: RainViewerService by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.rainviewer.com/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(RainViewerService::class.java)
    }
}
