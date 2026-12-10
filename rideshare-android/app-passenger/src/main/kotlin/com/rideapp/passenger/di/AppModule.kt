package com.rideapp.passenger.di

import android.content.Context
import com.rideapp.core.data.local.preferences.RecentDestinationsPreferences
import com.rideapp.core.data.local.preferences.SessionPreferences
import com.rideapp.core.data.remote.SupabaseClientProvider
import com.rideapp.core.data.remote.createSupabaseClient
import com.rideapp.core.data.repository.AuthRepositoryImpl
import com.rideapp.core.data.repository.FareRepositoryImpl
import com.rideapp.core.data.repository.RatingRepositoryImpl
import com.rideapp.core.data.repository.ReportRepositoryImpl
import com.rideapp.core.data.repository.TopUpRepositoryImpl
import com.rideapp.core.data.repository.TripRepositoryImpl
import com.rideapp.core.data.repository.WalletRepositoryImpl
import com.rideapp.core.domain.repository.AuthRepository
import com.rideapp.core.domain.repository.FareRepository
import com.rideapp.core.domain.repository.RatingRepository
import com.rideapp.core.domain.repository.ReportRepository
import com.rideapp.core.domain.repository.TopUpRepository
import com.rideapp.core.domain.repository.TripRepository
import com.rideapp.core.domain.repository.WalletRepository
import com.rideapp.core.domain.usecase.auth.GetCurrentUserUseCase
import com.rideapp.core.domain.usecase.auth.ResetPasswordUseCase
import com.rideapp.core.domain.usecase.auth.SignInUseCase
import com.rideapp.core.domain.usecase.auth.SignOutUseCase
import com.rideapp.core.domain.usecase.auth.SignUpDriverUseCase
import com.rideapp.core.domain.usecase.auth.SignUpPassengerUseCase
import com.rideapp.core.domain.usecase.fare.CalculateFareUseCase
import com.rideapp.core.domain.usecase.fare.GetFareConfigUseCase
import com.rideapp.core.domain.usecase.rating.GetUserRatingsUseCase
import com.rideapp.core.domain.usecase.rating.SubmitRatingUseCase
import com.rideapp.core.domain.usecase.report.SubmitReportUseCase
import com.rideapp.core.domain.usecase.trip.CancelTripUseCase
import com.rideapp.core.domain.usecase.trip.CreateTripUseCase
import com.rideapp.core.domain.usecase.trip.GetTripHistoryUseCase
import com.rideapp.core.domain.usecase.trip.ObserveTripStatusUseCase
import com.rideapp.core.domain.usecase.wallet.GetWalletBalanceUseCase
import com.rideapp.passenger.BuildConfig
import com.rideapp.passenger.data.remote.directions.DirectionsApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideSupabaseClient(): SupabaseClient =
        createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY
        )

    @Provides
    @Singleton
    fun provideSupabaseClientProvider(supabase: SupabaseClient): SupabaseClientProvider =
        SupabaseClientProvider(supabase)

    @Provides
    @Singleton
    fun provideSessionPreferences(@ApplicationContext context: Context): SessionPreferences =
        SessionPreferences(context)

    @Provides
    @Singleton
    fun provideAuthRepository(
        supabase: SupabaseClient,
        sessionPreferences: SessionPreferences,
        @ApplicationContext context: Context
    ): AuthRepository = AuthRepositoryImpl(supabase, sessionPreferences, context)

    // ─── Auth use cases ────────────────────────────────────────────────────────

    @Provides
    fun provideSignInUseCase(repo: AuthRepository) = SignInUseCase(repo)

    @Provides
    fun provideSignUpPassengerUseCase(repo: AuthRepository) = SignUpPassengerUseCase(repo)

    @Provides
    fun provideSignUpDriverUseCase(repo: AuthRepository) = SignUpDriverUseCase(repo)

    @Provides
    fun provideSignOutUseCase(repo: AuthRepository) = SignOutUseCase(repo)

    @Provides
    fun provideGetCurrentUserUseCase(repo: AuthRepository) = GetCurrentUserUseCase(repo)

    @Provides
    fun provideResetPasswordUseCase(repo: AuthRepository) = ResetPasswordUseCase(repo)

    // ─── HTTP client para Directions API ──────────────────────────────────────

    @Provides
    @Singleton
    fun provideHttpClient(): HttpClient = HttpClient(Android)

    // ─── Repositories ─────────────────────────────────────────────────────────

    @Provides
    @Singleton
    fun provideTripRepository(supabase: SupabaseClient): TripRepository =
        TripRepositoryImpl(supabase)

    @Provides
    @Singleton
    fun provideFareRepository(supabase: SupabaseClient): FareRepository =
        FareRepositoryImpl(supabase)

    @Provides
    @Singleton
    fun provideWalletRepository(supabase: SupabaseClient): WalletRepository =
        WalletRepositoryImpl(supabase)

    @Provides
    @Singleton
    fun provideRatingRepository(supabase: SupabaseClient): RatingRepository =
        RatingRepositoryImpl(supabase)

    @Provides
    @Singleton
    fun provideTopUpRepository(supabase: SupabaseClient): TopUpRepository =
        TopUpRepositoryImpl(supabase)

    @Provides
    @Singleton
    fun provideReportRepository(supabase: SupabaseClient): ReportRepository =
        ReportRepositoryImpl(supabase)

    @Provides
    @Singleton
    fun provideRecentDestinationsPreferences(
        @ApplicationContext context: Context
    ): RecentDestinationsPreferences = RecentDestinationsPreferences(context)

    // ─── Use cases ────────────────────────────────────────────────────────────

    @Provides
    fun provideCreateTripUseCase(repo: TripRepository) = CreateTripUseCase(repo)

    @Provides
    fun provideCancelTripUseCase(repo: TripRepository) = CancelTripUseCase(repo)

    @Provides
    fun provideObserveTripStatusUseCase(repo: TripRepository) = ObserveTripStatusUseCase(repo)

    @Provides
    fun provideGetTripHistoryUseCase(repo: TripRepository) = GetTripHistoryUseCase(repo)

    @Provides
    fun provideGetFareConfigUseCase(repo: FareRepository) = GetFareConfigUseCase(repo)

    @Provides
    fun provideCalculateFareUseCase(repo: FareRepository) = CalculateFareUseCase(repo)

    @Provides
    fun provideGetWalletBalanceUseCase(repo: WalletRepository) = GetWalletBalanceUseCase(repo)

    @Provides
    fun provideSubmitRatingUseCase(repo: RatingRepository) = SubmitRatingUseCase(repo)

    @Provides
    fun provideGetUserRatingsUseCase(repo: RatingRepository) = GetUserRatingsUseCase(repo)

    @Provides
    fun provideSubmitReportUseCase(repo: ReportRepository) = SubmitReportUseCase(repo)

    @Provides
    @Singleton
    fun provideDirectionsApiService(httpClient: HttpClient): DirectionsApiService =
        DirectionsApiService(httpClient)
}
