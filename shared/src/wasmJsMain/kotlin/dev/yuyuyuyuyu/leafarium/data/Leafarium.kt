package dev.yuyuyuyuyu.leafarium.data

import io.github.jan.supabase.SupabaseClient

class Leafarium(
    supabase: SupabaseClient,
    pushDevice: PushDevice,
) {
    private val sharedLeaves = SharedLeaves(supabase)
    val myAccount = MyAccount(supabase)
    val myLeaves = MyLeaves(supabase = supabase, myAccount = myAccount)
    val myFollows = MyFollows(supabase = supabase, myAccount = myAccount)
    val myLikes = MyLikes(supabase = supabase, myAccount = myAccount)
    val myShares = MyShares(supabase = supabase, myAccount = myAccount, allSharedLeaves = sharedLeaves)
    val myReplies = MyReplies(supabase = supabase, myAccount = myAccount)
    val myPushNotifications = MyPushNotifications(supabase = supabase, myAccount = myAccount, device = pushDevice)
    val forest = Forest(supabase = supabase, myLeaves = myLeaves, myFollows = myFollows, sharedLeaves = sharedLeaves)
    val follows = Follows(supabase)
    val trees = Trees(supabase = supabase, sharedLeaves = sharedLeaves)
}
