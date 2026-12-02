package com.dsmg11.nexstock.presentation.navigation

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dsmg11.nexstock.domain.model.AppFeature
import com.dsmg11.nexstock.presentation.auth.ForgotPasswordScreen
import com.dsmg11.nexstock.presentation.auth.LoginScreen
import com.dsmg11.nexstock.presentation.auth.RegisterScreen
import com.dsmg11.nexstock.presentation.catalog.CatalogScreen
import com.dsmg11.nexstock.presentation.catalog.ProductFormScreen
import com.dsmg11.nexstock.presentation.home.HomeScreen
import com.dsmg11.nexstock.presentation.profile.ProfileScreen
import com.dsmg11.nexstock.presentation.users.UsersScreen
import com.dsmg11.nexstock.presentation.stock.StockScreen
import com.dsmg11.nexstock.presentation.master.MasterDataScreen
import com.dsmg11.nexstock.presentation.suppliers.SupplierListScreen
import com.dsmg11.nexstock.presentation.suppliers.SupplierScreen
import com.dsmg11.nexstock.presentation.replenishment.ReplenishmentScreen
import com.dsmg11.nexstock.presentation.replenishment.OrderListScreen
import com.dsmg11.nexstock.presentation.replenishment.OrderScheduleScreen
import com.dsmg11.nexstock.presentation.dashboard.DashboardScreen
import com.dsmg11.nexstock.presentation.reception.ReceptionListScreen
import com.dsmg11.nexstock.presentation.reception.ReceptionRegisterScreen
import com.dsmg11.nexstock.presentation.replenishment.PendingOrdersScreen
import com.dsmg11.nexstock.presentation.returns.ReturnListScreen
import com.dsmg11.nexstock.presentation.assistant.AssistantScreen
import com.dsmg11.nexstock.presentation.rotation.RotationAnalysisScreen
import com.dsmg11.nexstock.presentation.sales.SalesScreen

@Composable
fun NexStockNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    sessionViewModel: SessionViewModel = hiltViewModel()
) {
    NavHost(
        navController = navController,
        startDestination = sessionViewModel.startDestination,
        modifier = modifier
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onGoToRegister = { navController.navigate(Screen.Register.route) },
                onGoToForgotPassword = { navController.navigate(Screen.ForgotPassword.route) }
            )
        }
        composable(Screen.Register.route) {
            RegisterScreen(
                onRegisterSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.ForgotPassword.route) {
            ForgotPasswordScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Home.route) {
            val context = LocalContext.current
            HomeScreen(
                onGoToProfile = { navController.navigate(Screen.Profile.route) },
                onOpenFeature = { feature ->
                    when (feature) {
                        AppFeature.USUARIOS -> navController.navigate(Screen.Users.route)
                        AppFeature.CATALOGO -> navController.navigate(Screen.Catalog.route)
                        AppFeature.STOCK -> navController.navigate(Screen.Stock.route)
                        AppFeature.MAESTROS -> navController.navigate(Screen.MasterData.route)
                        AppFeature.PROVEEDORES -> navController.navigate(Screen.Suppliers.route)
                        AppFeature.ORDENES_COMPRA -> navController.navigate(Screen.Orders.route)
                        AppFeature.RECEPCION -> navController.navigate(Screen.Reception.route)
                        AppFeature.DASHBOARD -> navController.navigate(Screen.Dashboard.route)
                        AppFeature.DEVOLUCIONES -> navController.navigate(Screen.Returns.route)
                        AppFeature.ASISTENTE -> navController.navigate(Screen.Assistant.route)
                        AppFeature.VENTAS -> navController.navigate(Screen.Sales.route)
                        AppFeature.ROTACION -> navController.navigate(Screen.Rotation.route)
                        else -> Toast.makeText(
                            context,
                            "${feature.title}: disponible en el Sprint ${feature.sprint}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Profile.route) {
            ProfileScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Users.route) {
            UsersScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Catalog.route) {
            CatalogScreen(
                onBack = { navController.popBackStack() },
                onAddProduct = { navController.navigate(Screen.ProductForm.createRoute()) },
                onEditProduct = { code -> navController.navigate(Screen.ProductForm.createRoute(code)) }
            )
        }
        composable(Screen.Stock.route) {
            StockScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.MasterData.route) {
            MasterDataScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Suppliers.route) {
            SupplierListScreen(
                onBack = { navController.popBackStack() },
                onAddSupplier = { navController.navigate(Screen.SupplierForm.route) }
            )
        }
        composable(Screen.SupplierForm.route) {
            SupplierScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Screen.ProductForm.route,
            arguments = listOf(
                navArgument("code") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) {
            ProductFormScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Replenishment.route) {
            ReplenishmentScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Orders.route) {
            OrderListScreen(
                onBack = { navController.popBackStack() },
                onNewRequest = { navController.navigate(Screen.Replenishment.route) },
                onSchedule = { navController.navigate(Screen.Schedule.route) },
                onPendingReport = { navController.navigate(Screen.PendingReport.route) }
            )
        }
        composable(Screen.Schedule.route) {
            OrderScheduleScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.PendingReport.route) {
            PendingOrdersScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Reception.route) {
            ReceptionListScreen(
                onBack = { navController.popBackStack() },
                onSelectOrder = { orderId ->
                    navController.navigate(Screen.ReceptionRegister.createRoute(orderId))
                }
            )
        }
        composable(
            route = Screen.ReceptionRegister.route,
            arguments = listOf(navArgument("orderId") { type = NavType.StringType })
        ) {
            ReceptionRegisterScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                onBack = { navController.popBackStack() },
                onOpenStock = { navController.navigate(Screen.Stock.route) },
                onOpenPendingOrders = { navController.navigate(Screen.PendingReport.route) }
            )
        }
        composable(Screen.Returns.route) {
            ReturnListScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Assistant.route) {
            AssistantScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Sales.route) {
            SalesScreen(onBack = { navController.popBackStack() })
        }
        composable(Screen.Rotation.route) {
            RotationAnalysisScreen(
                onBack = { navController.popBackStack() },
                onOpenReturns = { navController.navigate(Screen.Returns.route) }
            )
        }
    }
}