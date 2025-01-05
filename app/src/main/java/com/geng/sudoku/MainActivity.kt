package com.geng.sudoku

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.geng.sudoku.ui.theme.SudokuTheme

import com.geng.sudoku.helper.ConfigMainHelper
import com.geng.sudoku.helper.ConfigMain
import com.geng.sudoku.helper.Initalisation

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Init Everything
        Initalisation.init_everything(this)

        // read main config file
        val config: ConfigMain =  ConfigMainHelper.read(this)

        // val new_config = config.copy(name = "Super Sudoku")
        // ConfigMainHelper.write(this, new_config)

        enableEdgeToEdge()
        setContent {
            SudokuTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Greeting(
                        name = config.name,
                        language_selected = config.language_selected,
                        language_available = config.language_available,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, language_selected: String, language_available: List<String>, modifier: Modifier = Modifier) {
    if (false){
        Text(
            text = "name: $name",
            modifier = modifier
        )
    }
    if (true){
        Text(
            text = "language_selected $language_selected",
            modifier = modifier
        )
    }
    if (false){
        Text(
            text = "language_available $language_available",
            modifier = modifier
        )
    }

}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    SudokuTheme {
        Greeting("Android", "DE", listOf("DE", "US"))
    }
}