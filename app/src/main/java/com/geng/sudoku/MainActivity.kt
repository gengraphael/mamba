package com.geng.sudoku

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.geng.sudoku.databinding.MainPageBinding
import com.geng.sudoku.helper.Manager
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


class MainActivity : AppCompatActivity() {
    lateinit var adView: AdView
    private var adJob: Job? = null
    private val adInterval: Long = 30000
    private lateinit var binding: MainPageBinding
    val manager: Manager = Manager(this)

    @OptIn(DelicateCoroutinesApi::class)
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


        // on below line we are initializing
        // our mobile ads.
        MobileAds.initialize(this)

        // on below line we are initializing
        // our ad view with its id
        adView = findViewById(R.id.adView)

        // on below line we are
        // initializing our ad request.
        //adRequest = AdRequest.Builder().build()

        // on below line we are loading our
        // ad view with the ad request
        //adView.loadAd(adRequest)

        adJob = CoroutineScope(Dispatchers.Main).launch {
            val adRequest = AdRequest.Builder().build()
            adView.loadAd(adRequest)
            while (isActive) {
                delay(adInterval)
                loadAd()
            }
        }

        // https://developers.google.com/admob/android/quick-start?hl=de#kotlin

    }

    private fun updateBanner() {
        while (true) {
            //adRequest = AdRequest.Builder().build()
            //adView.loadAd(adRequest)
            //Thread.sleep(30000)
        }
    }

    private fun loadAd() {
        val adRequest = AdRequest.Builder().build()
        adView.loadAd(adRequest)
    }

    override fun onDestroy() {
        super.onDestroy()
        adJob?.cancel()
    }


}
