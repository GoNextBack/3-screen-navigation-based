package com.example.a3_screennavigation_based

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import java.util.UUID

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    RecipeApp()
                }
            }
        }
    }
}

@Composable
fun RecipeApp(viewModel: RecipeViewModel = viewModel()) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            RecipeBottomBar(
                navController = navController,
                currentRoute = currentRoute
            )
        }
    ) { innerPadding ->
        RecipeNavHost(
            navController = navController,
            padding = innerPadding,
            viewModel = viewModel
        )
    }
}

@Composable
private fun RecipeNavHost(
    navController: NavHostController,
    padding: PaddingValues,
    viewModel: RecipeViewModel
) {
    NavHost(
        navController = navController,
        startDestination = Routes.Home.route,
        modifier = Modifier.padding(padding)
    ) {
        composable(Routes.Home.route) {
            HomeScreen(
                recipes = viewModel.recipes,
                onRecipeClick = { recipeId ->
                    navController.navigate(Routes.Detail.route + "/$recipeId") {
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(
            route = Routes.Detail.routeWithArgument,
            arguments = listOf(navArgument(Routes.Detail.argument) { type = NavType.StringType })
        ) { entry ->
            DetailDestination(
                entry = entry,
                viewModel = viewModel,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.Add.route) {
            AddRecipeScreen(
                onSave = { title, ingredients, steps ->
                    val recipe = viewModel.addRecipe(
                        title = title,
                        ingredients = ingredients,
                        steps = steps
                    )
                    navController.navigate(Routes.Detail.route + "/${recipe.id}") {
                        popUpTo(Routes.Home.route) {
                            inclusive = false
                        }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(Routes.Settings.route) {
            SettingsScreen()
        }
    }
}

@Composable
private fun DetailDestination(
    entry: NavBackStackEntry,
    viewModel: RecipeViewModel,
    onBack: () -> Unit
) {
    val recipeId = entry.arguments?.getString(Routes.Detail.argument).orEmpty()
    val recipe = viewModel.recipeById(recipeId)

    if (recipe != null) {
        DetailScreen(recipe = recipe, onBack = onBack)
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Recipe not found",
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun RecipeBottomBar(
    navController: NavHostController,
    currentRoute: String?
) {
    val navItems = listOf(
        BottomDestination(Routes.Home, "Home", Icons.Filled.Home),
        BottomDestination(Routes.Add, "Add", Icons.Filled.Add),
        BottomDestination(Routes.Settings, "Settings", Icons.Filled.Settings)
    )

    NavigationBar {
        navItems.forEach { destination ->
            val selected = currentRoute == destination.route.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    navController.navigate(destination.route.route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { androidx.compose.material3.Icon(destination.icon, contentDescription = destination.label) },
                label = { Text(destination.label) }
            )
        }
    }
}

@Composable
private fun HomeScreen(
    recipes: List<Recipe>,
    onRecipeClick: (String) -> Unit
) {
    if (recipes.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No recipes yet. Add your first one!",
                style = MaterialTheme.typography.titleMedium
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(recipes) { recipe ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onRecipeClick(recipe.id) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = recipe.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${recipe.ingredients.size} ingredients",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailScreen(
    recipe: Recipe,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = recipe.title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
        item {
            Text(
                text = "Ingredients",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            recipe.ingredients.forEach { ingredient ->
                Text(text = "• $ingredient", style = MaterialTheme.typography.bodyLarge)
            }
        }
        item {
            Text(
                text = "Steps",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            recipe.steps.forEachIndexed { index, step ->
                Text(
                    text = "${index + 1}. $step",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
        item {
            Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text(text = "Back")
            }
        }
    }
}

@Composable
private fun AddRecipeScreen(
    onSave: (title: String, ingredients: List<String>, steps: List<String>) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var ingredients by rememberSaveable { mutableStateOf("") }
    var steps by rememberSaveable { mutableStateOf("") }
    val isValid = title.isNotBlank() && ingredients.isNotBlank() && steps.isNotBlank()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Add Recipe",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }
        item {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        item {
            OutlinedTextField(
                value = ingredients,
                onValueChange = { ingredients = it },
                label = { Text("Ingredients (comma separated)") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            OutlinedTextField(
                value = steps,
                onValueChange = { steps = it },
                label = { Text("Steps (newline separated)") },
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Button(
                onClick = {
                    onSave(
                        title.trim(),
                        ingredients.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                        steps.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
                    )
                    title = ""
                    ingredients = ""
                    steps = ""
                },
                enabled = isValid,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "Save")
            }
        }
    }
}

@Composable
private fun SettingsScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Customize your recipe experience here.",
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

data class BottomDestination(
    val route: Routes,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

sealed class Routes(val route: String) {
    data object Home : Routes("home")
    data object Detail : Routes("detail") {
        const val argument = "recipeId"
        val routeWithArgument = "$route/{$argument}"
    }
    data object Add : Routes("add")
    data object Settings : Routes("settings")
}

data class Recipe(
    val id: String,
    val title: String,
    val ingredients: List<String>,
    val steps: List<String>
)

class RecipeViewModel : ViewModel() {
    private val _recipes = mutableStateListOf(
        Recipe(
            id = UUID.randomUUID().toString(),
            title = "Classic Pancakes",
            ingredients = listOf("2 cups flour", "2 eggs", "1 1/2 cups milk", "1 tbsp sugar", "2 tsp baking powder"),
            steps = listOf("Mix dry ingredients.", "Beat in eggs and milk.", "Cook on a hot griddle until golden.")
        ),
        Recipe(
            id = UUID.randomUUID().toString(),
            title = "Tomato Basil Soup",
            ingredients = listOf("Tomatoes", "Fresh basil", "Vegetable stock", "Onion", "Garlic"),
            steps = listOf("Saute onion and garlic.", "Add tomatoes and stock.", "Simmer and blend until smooth.")
        )
    )

    val recipes: List<Recipe>
        get() = _recipes

    fun addRecipe(title: String, ingredients: List<String>, steps: List<String>): Recipe {
        val recipe = Recipe(
            id = UUID.randomUUID().toString(),
            title = title,
            ingredients = ingredients,
            steps = steps
        )
        _recipes.add(0, recipe)
        return recipe
    }

    fun recipeById(id: String): Recipe? = _recipes.find { it.id == id }
}
