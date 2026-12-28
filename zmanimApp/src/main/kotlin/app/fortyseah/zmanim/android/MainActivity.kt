package app.fortyseah.zmanim.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.fortyseah.luach.ui.LuachApp
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.luach.ui.NoPhone

class MainActivity : ComponentActivity() {
    private lateinit var model: LuachModel
    private lateinit var phone: AndroidPhone

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        model = (application as ZmanimApplication).model
        phone = AndroidPhone(this, model)
        model.phone = phone
        setContent { LuachApp(model) }
    }

    override fun onStart() {
        super.onStart()
        model.returnToApp()
    }

    override fun onStop() {
        model.leaveApp()
        super.onStop()
    }

    override fun onDestroy() {
        if (model.phone === phone) model.phone = NoPhone
        phone.close()
        super.onDestroy()
    }
}
