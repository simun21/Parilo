package com.example.parilo.data.remote;

import com.example.parilo.BuildConfig;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class SupabaseClient {

    private static SupabaseApi api;

    private SupabaseClient() {
    }

    public static boolean isConfigured() {
        return BuildConfig.SUPABASE_URL != null
                && !BuildConfig.SUPABASE_URL.isEmpty()
                && BuildConfig.SUPABASE_ANON_KEY != null
                && !BuildConfig.SUPABASE_ANON_KEY.isEmpty();
    }

    public static SupabaseApi getApi() {
        if (api == null) {
            Interceptor authInterceptor = chain -> {
                Request original = chain.request();
                Request request = original.newBuilder()
                        .header("apikey", BuildConfig.SUPABASE_ANON_KEY)
                        .header("Authorization", "Bearer " + BuildConfig.SUPABASE_ANON_KEY)
                        .header("Content-Type", "application/json")
                        .method(original.method(), original.body())
                        .build();
                return chain.proceed(request);
            };

            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BASIC);

            OkHttpClient client = new OkHttpClient.Builder()
                    .addInterceptor(authInterceptor)
                    .addInterceptor(logging)
                    .build();

            Retrofit retrofit = new Retrofit.Builder()
                    .baseUrl(ensureTrailingSlash(BuildConfig.SUPABASE_URL))
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();

            api = retrofit.create(SupabaseApi.class);
        }
        return api;
    }

    private static String ensureTrailingSlash(String url) {
        if (url.endsWith("/")) {
            return url;
        }
        return url + "/";
    }
}
