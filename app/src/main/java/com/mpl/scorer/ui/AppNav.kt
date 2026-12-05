package com.mpl.scorer.ui

import androidx.compose.runtime.*
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mpl.scorer.data.Repo

@Composable
fun AppNav() {
    val nav = rememberNavController()
    var isAdmin by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { if (Repo.signedIn) isAdmin = Repo.isAdmin() }

    NavHost(nav, startDestination = "viewer") {
        // ---------- Viewer panel (no login) ----------
        composable("viewer") {
            ViewerHomeScreen(
                onMatch = { nav.navigate("match/$it") },
                onPoints = { nav.navigate("points") },
                onAdmin = { nav.navigate(if (isAdmin) "admin" else "login") }
            )
        }
        composable("match/{id}", listOf(navArgument("id") { type = NavType.StringType })) {
            MatchDetailScreen(it.arguments!!.getString("id")!!) { nav.popBackStack() }
        }
        composable("points") { PointsScreen { nav.popBackStack() } }

        // ---------- Login ----------
        composable("login") {
            LoginScreen(
                onBack = { nav.popBackStack() },
                onAdminOk = {
                    isAdmin = true
                    nav.navigate("admin") { popUpTo("login") { inclusive = true } }
                }
            )
        }

        // ---------- Admin panel ----------
        composable("admin") {
            AdminHomeScreen(
                onTeams = { nav.navigate("teams") },
                onNewMatch = { nav.navigate("newmatch") },
                onScore = { nav.navigate("scorer/$it") },
                onExit = { nav.popBackStack() },
                onSignOut = {
                    Repo.signOut(); isAdmin = false
                    nav.navigate("viewer") { popUpTo("viewer") { inclusive = true } }
                }
            )
        }
        composable("teams") { TeamsScreen({ nav.popBackStack() }) { nav.navigate("team/$it") } }
        composable("team/{id}", listOf(navArgument("id") { type = NavType.StringType })) {
            TeamScreen(it.arguments!!.getString("id")!!) { nav.popBackStack() }
        }
        composable("newmatch") { NewMatchScreen({ nav.popBackStack() }) { nav.popBackStack() } }
        composable("scorer/{id}", listOf(navArgument("id") { type = NavType.StringType })) {
            ScorerScreen(it.arguments!!.getString("id")!!) { nav.popBackStack() }
        }
    }
}
