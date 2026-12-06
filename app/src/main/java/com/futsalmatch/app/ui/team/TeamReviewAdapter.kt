package com.futsalmatch.app.ui.team

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.futsalmatch.app.databinding.ItemTeamReviewBinding
import com.futsalmatch.app.model.ReviewWithReviewer
import com.futsalmatch.app.util.FormatUtil
import java.util.Locale

/**
 * Adapter RecyclerView untuk menampilkan daftar komentar review tertulis
 * yang diterima oleh suatu tim dari tim-tim lawannya pada halaman DetailTimActivity.
 */
class TeamReviewAdapter(
    private val items: List<ReviewWithReviewer>
) : RecyclerView.Adapter<TeamReviewAdapter.ReviewViewHolder>() {

    class ReviewViewHolder(val binding: ItemTeamReviewBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReviewViewHolder {
        val binding = ItemTeamReviewBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ReviewViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ReviewViewHolder, position: Int) {
        val item = items[position]
        val review = item.review
        val avg = FormatUtil.computeSingleReviewAverage(review)

        with(holder.binding) {
            // Menampilkan nama tim penilai dan rata-rata nilai 3 aspek review
            tvReviewerName.text = item.reviewerTeamName
            tvReviewAvgScore.text = String.format(Locale.US, "%.1f", avg)

            // Menampilkan rincian nilai 3 aspek beserta tanggal pengiriman review
            tvReviewMeta.text =
                "Sportivitas ${review.ratingSportivitas} · Waktu ${review.ratingKetepatanWaktu} · Skill ${review.ratingSkillMatch} · ${FormatUtil.formatDateFull(review.tanggalSubmit)}"

            // Menampilkan isi catatan teks review
            tvReviewComment.text = review.catatanTeks.ifBlank { "-" }
        }
    }

    override fun getItemCount(): Int = items.size
}
