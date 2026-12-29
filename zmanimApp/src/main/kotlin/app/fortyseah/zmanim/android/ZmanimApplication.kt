package app.fortyseah.zmanim.android

import android.app.Application
import app.fortyseah.luach.ui.LuachModel
import app.fortyseah.store.Store
import app.fortyseah.store.openDriver

/** Holds the database and the screens' model for the app's whole life; the model's phone is the open activity's. */
class ZmanimApplication : Application() {
    val model: LuachModel by lazy { LuachModel(Store(openDriver(this))) }
}
