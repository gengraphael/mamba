package com.geng.sudoku

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Space
import androidx.appcompat.app.AppCompatActivity
import com.geng.sudoku.databinding.MainPageBinding
import com.geng.sudoku.helper.ConfigMainHelper
import com.geng.sudoku.helper.LanguageHelper
import com.geng.sudoku.helper.Manager
import com.geng.sudoku.helper.languageToLocale
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

var isAdfree: Boolean = false

class MainActivity : AppCompatActivity() {



    private lateinit var binding: MainPageBinding
    val manager: Manager = Manager(this)

    @OptIn(DelicateCoroutinesApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        (SystemApplication.instance as SystemApplication).context = this
        (SystemApplication.instance as SystemApplication).density = resources.displayMetrics.density

        // init Language
        ConfigMainHelper().readLanguage(this)?.let { LanguageHelper().changeLanguage(it) }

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



        // https://developers.google.com/admob/android/quick-start?hl=de#kotlin
        // https://developers.google.com/android/reference/com/google/android/gms/ads/AdSize
        // https://play.google.com/sdks/details/com-google-android-gms-play-services-ads
        // https://admob.google.com/signup?pli=1&sac=true
        // app:adUnitId="ca-app-pub-5813141346456864~8767389689"



    }
}
