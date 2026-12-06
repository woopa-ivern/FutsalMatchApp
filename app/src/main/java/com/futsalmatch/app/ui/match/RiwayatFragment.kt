package com.futsalmatch.app.ui.match

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.futsalmatch.app.data.supabase.SupabaseRepository
import com.futsalmatch.app.databinding.FragmentRiwayatBinding
import com.futsalmatch.app.model.MatchWithTeams
import com.futsalmatch.app.util.SessionManager
import kotlinx.coroutines.launch

/**
 * Halaman Riwayat Match khusus Member.
 * Memuat daftar pertandingan tim dari Supabase dan menyediakan FAB (+) untuk mencatat match baru.
 */
class RiwayatFragment : Fragment() {
    private var _binding: FragmentRiwayatBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: MatchHistoryAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRiwayatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Setup RecyclerView riwayat match dengan callback klik ke DetailMatchActivity
        val myTeamId = SessionManager.getTeamId(requireContext())
        adapter = MatchHistoryAdapter(myTeamId, emptyList()) { clicked ->
            val intent = Intent(requireContext(), DetailMatchActivity::class.java)
            intent.putExtra(DetailMatchActivity.EXTRA_MATCH_ID, clicked.match.id)
            startActivity(intent)
        }
        binding.rvRiwayatMatch.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRiwayatMatch.adapter = adapter

        // Tombol cepat FAB (+) untuk membuka form Catat Match
        binding.fabTambahMatch.setOnClickListener {
            startActivity(Intent(requireContext(), TambahMatchActivity::class.java))
        }
    }

    // Refresh daftar match tiap kali kembali dari TambahMatchActivity atau DetailMatchActivity
    override fun onResume() {
        super.onResume()
        if (_binding != null) {
            loadMatches()
        }
    }

    // Mengambil riwayat match tim aktif beserta detail tim home & away dari Supabase
    private fun loadMatches() {
        val myTeamId = SessionManager.getTeamId(requireContext())
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val matches = SupabaseRepository.getMatchesForTeam(myTeamId)
                val items = matches.mapNotNull { match ->
                    val home = SupabaseRepository.getTeamById(match.teamHomeId)
                    val away = SupabaseRepository.getTeamById(match.teamAwayId)
                    if (home != null && away != null) MatchWithTeams(match, home, away) else null
                }

                binding.tvRiwayatSubtitle.text = "${items.size} match"
                adapter.updateData(items)
                binding.tvEmptyRiwayat.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                Toast.makeText(requireContext(), "Gagal memuat riwayat match: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onDestroyView() {
        binding.rvRiwayatMatch.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
