package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AdMobManager(private val appContext: Context) {

    private val tag = "DispoolAds"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var matchCounter = 0

    private val _isSdkReady = MutableStateFlow(false)
    val isSdkReady: StateFlow<Boolean> = _isSdkReady.asStateFlow()

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    private var initStarted = false

    fun initialize() {
        if (initStarted) return
        initStarted = true
        scope.launch(Dispatchers.IO) {
            runCatching {
                MobileAds.initialize(appContext) {
                    scope.launch(Dispatchers.Main.immediate) {
                        _isSdkReady.value = true
                        loadInterstitial()
                        loadRewarded()
                    }
                }
            }.onFailure { e ->
                Log.w(tag, "MobileAds init skipped: ${e.message}")
            }
        }
    }

    fun loadInterstitial() {
        if (!_isSdkReady.value || interstitialAd != null) return
        runCatching {
            val adUnitId = appContext.getString(R.string.admob_interstitial_id)
            val request = AdRequest.Builder().build()
            InterstitialAd.load(
                appContext,
                adUnitId,
                request,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.d(tag, "Interstitial failed to load: ${error.message}")
                        interstitialAd = null
                    }
                }
            )
        }.onFailure { e ->
            Log.w(tag, "Interstitial load error: ${e.message}")
        }
    }

    fun loadRewarded() {
        if (!_isSdkReady.value || rewardedAd != null) return
        runCatching {
            val adUnitId = appContext.getString(R.string.admob_rewarded_id)
            val request = AdRequest.Builder().build()
            RewardedAd.load(
                appContext,
                adUnitId,
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        _isRewardedReady.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.d(tag, "Rewarded failed to load: ${error.message}")
                        rewardedAd = null
                        _isRewardedReady.value = false
                    }
                }
            )
        }.onFailure { e ->
            Log.w(tag, "Rewarded load error: ${e.message}")
        }
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onNotReady: () -> Unit
    ) {
        val ad = rewardedAd
        if (ad == null) {
            loadRewarded()
            onNotReady()
            return
        }

        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                rewardedAd = null
                _isRewardedReady.value = false
            }

            override fun onAdDismissedFullScreenContent() {
                loadRewarded()
                if (earned) {
                    onRewardEarned()
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                _isRewardedReady.value = false
                loadRewarded()
                onNotReady()
            }
        }

        ad.show(activity) {
            earned = true
        }
    }

    fun maybeShowInterstitial(
        activity: Activity,
        onFinished: () -> Unit
    ) {
        matchCounter++
        if (matchCounter % 2 != 0) {
            onFinished()
            return
        }

        val ad = interstitialAd
        if (ad == null) {
            loadInterstitial()
            onFinished()
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                loadInterstitial()
                onFinished()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitialAd = null
                loadInterstitial()
                onFinished()
            }
        }
        ad.show(activity)
    }
}

@Composable
fun AdMobBannerBar(
    isSdkReady: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isSdkReady) return

    val context = LocalContext.current
    var adFailed by remember { mutableStateOf(false) }

    val adView = remember(context) {
        runCatching {
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = context.getString(R.string.admob_banner_id)
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        adFailed = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        adFailed = true
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        }.getOrNull()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, adView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> runCatching { adView?.resume() }
                Lifecycle.Event.ON_PAUSE -> runCatching { adView?.pause() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { adView?.destroy() }
        }
    }

    if (adView != null && !adFailed) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("admob_banner_bar"),
            contentAlignment = Alignment.Center
        ) {
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { adView }
            )
        }
    }
}
