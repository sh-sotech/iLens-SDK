package com.okra.lisbondemo

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.okra.lisbondemo.databinding.ActivityMainBinding
import com.okra.lisbondemo.ui.IlensActivity
import com.okra.lisbondemo.ui.audio.AudioActivity
import com.okra.lisbondemo.ui.chat.AIChatActivity
import com.okra.lisbondemo.ui.chat.TextDisplayActivity
import com.okra.lisbondemo.ui.fitness.MotionDataActivity
import com.okra.lisbondemo.ui.navgation.NavigationActivity
import com.okra.lisbondemo.ui.noti.NotificationActivity
import com.okra.lisbondemo.ui.ota.OkraOtaActivity
import com.okra.lisbondemo.ui.pic.PicturesActivity
import com.okra.lisbondemo.ui.lyrics.LyricsActivity
import com.okra.lisbondemo.ui.translation.TranslationActivity
import com.okra.lisbondemo.utils.clickWithTrigger

/**
 * MainActivity
 * Work order entry point, provide various functional guidance entry points
 */
class MainActivity : AppCompatActivity() {

    private val mBinding by lazy { ActivityMainBinding.inflate(layoutInflater) }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        permissions.forEach { (perm, granted) ->
            Log.d("Permissions", "$perm granted = $granted")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        this.enableEdgeToEdge()
        setContentView(mBinding.root)
        initViews()
        requestAllPermissions()
    }
    
    override fun onResume() {
        super.onResume()
    }

    private fun requestAllPermissions() {
        val permissionsToRequest = mutableListOf(
            // Bluetooth
            android.Manifest.permission.BLUETOOTH,
            android.Manifest.permission.BLUETOOTH_ADMIN,
            // Call
            android.Manifest.permission.ANSWER_PHONE_CALLS,
            android.Manifest.permission.CALL_PHONE,
            android.Manifest.permission.READ_CALL_LOG,
            android.Manifest.permission.READ_CONTACTS,
            android.Manifest.permission.READ_PHONE_STATE,
            // LOCATION
            android.Manifest.permission.ACCESS_FINE_LOCATION,
            android.Manifest.permission.ACCESS_COARSE_LOCATION,
            // Network
            android.Manifest.permission.INTERNET,
            android.Manifest.permission.ACCESS_NETWORK_STATE,
            android.Manifest.permission.ACCESS_WIFI_STATE,
            android.Manifest.permission.CHANGE_WIFI_STATE,
            // other
            android.Manifest.permission.VIBRATE,
            android.Manifest.permission.WAKE_LOCK,
            android.Manifest.permission.RECEIVE_SMS,
            android.Manifest.permission.RECORD_AUDIO,
            android.Manifest.permission.FOREGROUND_SERVICE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            permissionsToRequest +=  android.Manifest.permission.ACCESS_BACKGROUND_LOCATION
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissionsToRequest +=  android.Manifest.permission.BLUETOOTH_CONNECT
            permissionsToRequest +=  android.Manifest.permission.BLUETOOTH_SCAN
            permissionsToRequest +=  android.Manifest.permission.BLUETOOTH_ADVERTISE
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionsToRequest +=  android.Manifest.permission.POST_NOTIFICATIONS
            permissionsToRequest +=  android.Manifest.permission.READ_MEDIA_IMAGES
            permissionsToRequest +=  android.Manifest.permission.READ_MEDIA_VIDEO
            permissionsToRequest +=  android.Manifest.permission.READ_MEDIA_AUDIO
        }

        if (Build.VERSION.SDK_INT >= 34) {
            permissionsToRequest +=  android.Manifest.permission.FOREGROUND_SERVICE_CONNECTED_DEVICE
        }
        permissionLauncher.launch(permissionsToRequest.toTypedArray())
    }

    private fun initViews() {
        mBinding.apply {
            // Navigation buttons for each function are set.
            tvState.clickWithTrigger {  startActivity(Intent(this@MainActivity,IlensActivity::class.java)) }
            tvFitness.clickWithTrigger { startActivity(Intent(this@MainActivity,MotionDataActivity::class.java)) }
            tvNavigation.clickWithTrigger { startActivity(Intent(this@MainActivity,NavigationActivity::class.java)) }
            tvTranslate.clickWithTrigger {  startActivity(Intent(this@MainActivity,TranslationActivity::class.java))}
            tvAI.clickWithTrigger { startActivity(Intent(this@MainActivity,AIChatActivity::class.java)) }
            tvNotification.clickWithTrigger { startActivity(Intent(this@MainActivity,NotificationActivity::class.java)) }
            tvOta.clickWithTrigger { startActivity(Intent(this@MainActivity,OkraOtaActivity::class.java)) }
            tvRecord.clickWithTrigger { startActivity(Intent(this@MainActivity,AudioActivity::class.java)) }
            tvPic.clickWithTrigger { startActivity(Intent(this@MainActivity,PicturesActivity::class.java)) }
            tvLyrics.clickWithTrigger { startActivity(Intent(this@MainActivity,LyricsActivity::class.java)) }
            tvTextDisplay.clickWithTrigger { startActivity(Intent(this@MainActivity,TextDisplayActivity::class.java)) }
        }
    }
}