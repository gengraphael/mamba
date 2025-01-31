package com.geng.sudoku

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.geng.sudoku.databinding.MainPageBinding
import com.geng.sudoku.helper.ConfigMain
import com.geng.sudoku.helper.ConfigMainHelper
import com.geng.sudoku.helper.Initalisation
import com.geng.sudoku.helper.Manager


class MainActivity : AppCompatActivity() {

    private lateinit var binding: MainPageBinding
    val manager: Manager = Manager(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (SystemApplication.instance as SystemApplication).context = this
        (SystemApplication.instance as SystemApplication).density = resources.displayMetrics.density

        // Init Everything
        //Initalisation.init_everything(this)

        // read main config file
        //val config: ConfigMain =  ConfigMainHelper.read(this)

        // val new_config = config.copy(name = "Super Sudoku")
        // ConfigMainHelper.write(this, new_config)

        //enableEdgeToEdge()

        //binding = MainPageBinding.inflate(layoutInflater)
        //setContentView(binding.root)

        //setContentView(R.layout.main_page)

        manager.mainPage()


    }
}
