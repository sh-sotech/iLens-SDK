package com.okra.lisbondemo.base;


import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.okra.lisbondemo.App
import com.okra.lisbondemo.utils.IlensUtils
import com.gyf.immersionbar.ImmersionBar

abstract class BaseActivity : AppCompatActivity() {

    private var mFragmentProvider: ViewModelProvider? = null
    private var mActivityProvider: ViewModelProvider? = null
    private var mApplicationProvider: ViewModelProvider? = null
     val mMac by lazy { IlensUtils.getMac() }
    abstract fun observeViewModel()

    protected abstract fun initViewBinding()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initViewBinding()
        observeViewModel()
        setPadding()
    }

    override fun onResume() {
        super.onResume()
        App.INSTANCE.setCurActivity(this)
    }


    protected open fun setPadding(){
        ImmersionBar.with(this).statusBarDarkFont(true).init();
    }

    protected open fun <T : ViewModel> getFragmentScopeViewModel(modelClass: Class<T>): T {
        if (mFragmentProvider == null) {
            mFragmentProvider = ViewModelProvider(this)
        }
        return mFragmentProvider!!.get(modelClass)
    }

    protected open fun <T : ViewModel> getActivityScopeViewModel(modelClass: Class<T>): T {
        if (mActivityProvider == null) {
            mActivityProvider = ViewModelProvider(this)
        }
        return mActivityProvider!!.get(modelClass)
    }

    protected open fun <T : ViewModel> getApplicationScopeViewModel(modelClass: Class<T>): T {
        if (mApplicationProvider == null) {
            mApplicationProvider =
                ViewModelProvider(this.applicationContext as App)
        }
        return mApplicationProvider!!.get(modelClass)
    }

    override fun onDestroy() {
        super.onDestroy()
    }


}