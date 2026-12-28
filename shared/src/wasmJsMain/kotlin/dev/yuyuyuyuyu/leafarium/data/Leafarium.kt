package dev.yuyuyuyuyu.leafarium.data

import io.github.jan.supabase.SupabaseClient

class Leafarium(
    supabase: SupabaseClient,
) {
    val myAccount = MyAccount(supabase)
    val myLeaves = MyLeaves(supabase = supabase, myAccount = myAccount)
    val myFollows = MyFollows(supabase = supabase, myAccount = myAccount)
    val myLikes = MyLikes(supabase = supabase, myAccount = myAccount)
    val forest = Forest(supabase = supabase, myLeaves = myLeaves, myFollows = myFollows)
    val trees = Trees(supabase)
}
