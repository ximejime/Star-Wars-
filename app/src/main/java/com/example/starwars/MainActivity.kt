package com.example.starwars

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewModelScope
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET


data class Character(
    val name: String,
    val url: String
)

data class SwapiResponse(
    val results: List<Character>
)


interface StarWarsApiService {
    @GET("people/")
    suspend fun getCharacters(): SwapiResponse
}

object RetrofitClient {
    private const val BASE_URL = "https://swapi.py4e.com/api/"

    val apiService: StarWarsApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(StarWarsApiService::class.java)
    }
}


class StarWarsRepository {
    private val api = RetrofitClient.apiService
    suspend fun getCharacters() = api.getCharacters().results
}


sealed class UserState {
    object Loading : UserState()
    data class Success(val characters: List<Character>) : UserState()
    data class Error(val message: String) : UserState()
}


class StarWarsViewModel : ViewModel() {
    private val repository = StarWarsRepository()
    var state by mutableStateOf<UserState>(UserState.Loading)
        private set

    init {
        fetchCharacters()
    }

    fun fetchCharacters() {
        viewModelScope.launch {
            state = UserState.Loading
            try {
                val results = repository.getCharacters()
                state = UserState.Success(results)
            } catch (e: Exception) {
                state = UserState.Error("Error de conexión galáctica: ${e.localizedMessage}")
            }
        }
    }
}


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color(0xFF000000)
            ) {
                StarWarsScreen()
            }
        }
    }
}

@Composable
fun StarWarsScreen(viewModel: StarWarsViewModel = viewModel()) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = "STAR WARS CHARACTERS",
            style = MaterialTheme.typography.headlineMedium,
            color = Color(0xFFFFE81F)
        )
        Spacer(modifier = Modifier.height(16.dp))

        when (val currentState = viewModel.state) {
            is UserState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFFFE81F))
                }
            }
            is UserState.Success -> {
                LazyColumn {
                    items(currentState.characters) { character ->
                        CharacterCard(character)
                    }
                }
            }
            is UserState.Error -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = currentState.message, color = Color.Red)
                    Button(
                        onClick = { viewModel.fetchCharacters() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFE81F))
                    ) {
                        Text("Reintentar", color = Color.Black)
                    }
                }
            }
        }
    }
}

@Composable
fun CharacterCard(character: Character) {
    val id = character.url.split("/").filter { it.isNotEmpty() }.last()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1C1C1C))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = "https://picsum.photos/seed/sw-$id/200",
                contentDescription = null,
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = character.name,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White
            )
        }
    }
}