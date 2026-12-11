package cstjean.mobile2.carnetrando.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import cstjean.mobile2.carnetrando.CarnetRandoApplication
import cstjean.mobile2.carnetrando.location.LocalisationClient
import cstjean.mobile2.carnetrando.network.MeteoRepository
import cstjean.mobile2.carnetrando.ui.navigation.AjoutRoute
import cstjean.mobile2.carnetrando.ui.navigation.DetailsRoute
import cstjean.mobile2.carnetrando.ui.navigation.ListeRoute
import cstjean.mobile2.carnetrando.ui.screens.AjoutScreen
import cstjean.mobile2.carnetrando.ui.screens.DetailsScreen
import cstjean.mobile2.carnetrando.ui.screens.ListeScreen
import cstjean.mobile2.carnetrando.viewmodel.AjoutViewModel
import cstjean.mobile2.carnetrando.viewmodel.DetailsViewModel
import cstjean.mobile2.carnetrando.viewmodel.RandosViewModel

@Composable
fun CarnetRandoApp() {
    val navController = rememberNavController()
    val context = LocalContext.current.applicationContext
    val repository = (context as CarnetRandoApplication).repository

    NavHost(navController = navController, startDestination = ListeRoute) {
        composable<ListeRoute> {
            ListeScreen(
                viewModel = viewModel(factory = viewModelFactory {
                    initializer { RandosViewModel(repository) }
                }),
                // TODO 3.1 (fiche 05) : naviguer vers l'ajout et vers les détails
                // Indice : navController.navigate(DetailsRoute(idRando = id))
                onAjouterClick = { navController.navigate(AjoutRoute) },
                onRandoClick = { id -> navController.navigate(DetailsRoute(idRando = id)) }
            )
        }

        // TODO 3.2 (fiche 05) : ajouter la destination AjoutRoute
        // Indice : composable<AjoutRoute> { AjoutScreen(viewModel = ..., onTermine = { navController.popBackStack() }) }
        // Indice : AjoutViewModel(repository, LocalisationClient(context))
        composable<AjoutRoute> {
            AjoutScreen(
                viewModel = viewModel(factory = viewModelFactory {
                    initializer { AjoutViewModel(repository, LocalisationClient(context)) }
                }),
                onTermine = { navController.popBackStack() }
            )
        }

        // TODO 3.3 (fiche 05) : ajouter la destination DetailsRoute et lire son paramètre
        // Indice : backStackEntry.toRoute<DetailsRoute>() puis DetailsViewModel(repository, MeteoRepository(), route.idRando)
        // TODO 8.3 (fiche 12) : y brancher le deep link carnetrando://rando/{id}
        // Indice : deepLinks = listOf(navDeepLink<DetailsRoute>(basePath = "carnetrando://rando"))
        composable<DetailsRoute>(
            deepLinks = listOf(navDeepLink<DetailsRoute>(basePath = "carnetrando://rando"))
        ) { backStackEntry ->
            val route: DetailsRoute = backStackEntry.toRoute()
            DetailsScreen(
                viewModel = viewModel(factory = viewModelFactory {
                    initializer { DetailsViewModel(repository, MeteoRepository(), route.idRando) }
                }),
                onRetour = { navController.popBackStack() }
            )
        }
    }
}
