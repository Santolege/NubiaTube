package com.nubiatube.app.ui

import android.graphics.Color
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.nubiatube.app.data.LiveChatMessage
import com.nubiatube.app.databinding.ItemChatMessageBinding

class LiveChatAdapter : RecyclerView.Adapter<LiveChatAdapter.VH>() {

    private val items = ArrayList<LiveChatMessage>(120)
    private val seenIds = HashSet<String>()

    fun addMessages(newMessages: List<LiveChatMessage>) {
        val added = newMessages.filter { seenIds.add(it.id) }
        if (added.isEmpty()) return
        val start = items.size
        items.addAll(added)
        if (items.size > 150) {
            val trim = items.size - 150
            repeat(trim) { items.removeAt(0) }
            notifyDataSetChanged()
        } else {
            notifyItemRangeInserted(start, added.size)
        }
    }

    fun clear() {
        items.clear()
        seenIds.clear()
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val b = ItemChatMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VH(b)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    class VH(private val b: ItemChatMessageBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(msg: LiveChatMessage) {
            val sb = SpannableStringBuilder()
            if (msg.isSuperChat && msg.superChatAmount.isNotBlank()) {
                val scTag = "[${msg.superChatAmount}] "
                val scStart = sb.length
                sb.append(scTag)
                sb.setSpan(ForegroundColorSpan(Color.parseColor("#FFD54F")), scStart, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(StyleSpan(Typeface.BOLD), scStart, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                b.chatRow.setBackgroundColor(Color.parseColor("#66FFB300"))
            } else {
                b.chatRow.setBackgroundColor(Color.TRANSPARENT)
            }

            val authorColor = when {
                msg.isOwner -> Color.parseColor("#FFD54F")
                msg.isModerator -> Color.parseColor("#448AFF")
                else -> Color.parseColor("#80CBC4")
            }
            val aStart = sb.length
            sb.append(msg.author)
            sb.append(": ")
            sb.setSpan(ForegroundColorSpan(authorColor), aStart, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            sb.setSpan(StyleSpan(Typeface.BOLD), aStart, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

            val mStart = sb.length
            sb.append(msg.message)
            sb.setSpan(ForegroundColorSpan(Color.WHITE), mStart, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)

            b.tvChatLine.text = sb
        }
    }
}
