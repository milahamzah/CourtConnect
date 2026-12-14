package com.example.courtconnect.data

import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.realtime.Realtime

object SupabaseClient {
    // TODO: Replace with your actual Supabase Project URL and Anon Key
    private const val SUPABASE_URL = "https://pwdhrucpeonciueytduf.supabase.co"
    private const val SUPABASE_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6InB3ZGhydWNwZW9uY2l1ZXl0ZHVmIiwicm9sZSI6ImFub24iLCJpYXQiOjE3ODEyNjkwODQsImV4cCI6MjA5Njg0NTA4NH0.KSceiykrJPBDPZNbepEDr61_wImp08Z1oYTYz_EvZ50"


    val client = createSupabaseClient(
        supabaseUrl = SUPABASE_URL,
        supabaseKey = SUPABASE_KEY
    ) {
        install(Postgrest)
        install(Auth)
        install(Realtime)
    }
}
