package com.nubiatube.app.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.nubiatube.app.NubiaTubeApp
import com.nubiatube.app.R
import com.nubiatube.app.data.ChannelSubscription
import com.nubiatube.app.databinding.ActivityChannelBinding
import kotlinx.coroutines.launch

class ChannelActivity : AppCompatActivity() {

    private lateinit var b: ActivityChannelBinding
    private lateinit var adapter: VideoAdapter
    private var channelId = ""
    private var channelName = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityChannelBinding.inflate(layoutInflater)
        setContentView(b.root)

        channelId = intent.getStringExtra("channelId") ?: ""
        channelName = intent.getStringExtra("channelName") ?: "Канал"
        b.tvChannelHeader.text = channelName

        b.btnChannelBack.setOnClickListener { finish() }

        updateSubBtn()
        b.btnChannelSub.setOnClickListener {
            NubiaTubeApp.instance.store.toggleSubscription(
                ChannelSubscription(channelId, channelName)
            )
            updateSubBtn()
        }

        adapter = VideoAdapter { video ->
            startActivity(Intent(this, PlayerActivity::class.java).apply {
                putExtra("videoId", video.id)
                putExtra("title", video.title)
                putExtra("channelName", video.channelName)
                putExtra("channelId", video.channelId)
                putExtra("isLive", video.isLive)
            })
        }
        b.rvChannelVideos.layoutManager = LinearLayoutManager(this)
        b.rvChannelVideos.adapter = adapter

        if (channelId.isNotBlank()) {
            lifecycleScope.launch {
                runCatching { NubiaTubeApp.instance.api.fetchChannelVideos(channelId) }
                    .onSuccess { list ->
                        b.pbChannel.visibility = View.GONE
                        adapter.submitList(list)
                    }
                    .onFailure {
                        b.pbChannel.visibility = View.GONE
                        Toast.makeText(this@ChannelActivity, "Ошибка загрузки канала", Toast.LENGTH_SHORT).show()
                    }
            }
        } else {
            b.pbChannel.visibility = View.GONE
        }
    }

    private fun updateSubBtn() {
        val sub = NubiaTubeApp.instance.store.isSubscribed(channelId)
        b.btnChannelSub.text = if (sub) "Вы подписаны" else "Подписаться"
        b.btnChannelSub.setBackgroundResource(
            if (sub) R.drawable.bg_pill_button else R.drawable.bg_go_live_btn
        )
    }
}
