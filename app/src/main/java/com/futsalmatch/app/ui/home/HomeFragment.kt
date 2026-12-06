package com.futsalmatch.app.ui.home

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.futsalmatch.app.BaseActivity
import com.futsalmatch.app.R
import com.futsalmatch.app.auth.LoginActivity
import com.futsalmatch.app.data.SkillLevel
import com.futsalmatch.app.data.supabase.SupabaseRepository
import com.futsalmatch.app.databinding.FragmentHomeBinding
import com.futsalmatch.app.model.TeamSummary
import com.futsalmatch.app.ui.match.FormReviewActivity
import com.futsalmatch.app.ui.match.TambahMatchActivity
import com.futsalmatch.app.ui.team.DetailTimActivity
import com.futsalmatch.app.ui.team.TeamAdapter
import com.futsalmatch.app.util.AvatarHelper
import com.futsalmatch.app.util.FormatUtil
import com.futsalmatch.app.util.SessionManager
import com.futsalmatch.app.util.TeamQueryHelper
import kotlinx.coroutines.launch

/**
 * Halaman Beranda utama yang beradaptasi otomatis untuk mode Guest dan Member.
 * Seluruh data tim dan match diambil dari Supabase melalui Coroutine.
 */
class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private lateinit var teamAdapter: TeamAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Inisialisasi RecyclerView untuk daftar Rating Tertinggi (Guest) atau Rekomendasi Lawan (Member)
        teamAdapter = TeamAdapter(emptyList()) { summary ->
            val intent = Intent(requireContext(), DetailTimActivity::class.java)
            intent.putExtra(DetailTimActivity.EXTRA_TEAM_ID, summary.team.id)
            startActivity(intent)
        }
        binding.rvHomeTeams.layoutManager = LinearLayoutManager(requireContext())
        binding.rvHomeTeams.adapter = teamAdapter

        setupClicks()
    }

    // Memuat ulang data terbaru dari Supabase setiap kali halaman kembali tampil
    override fun onResume() {
        super.onResume()
        if (_binding != null) {
            loadHomeData()
        }
    }

    // Menyiapkan seluruh aksi klik tombol dan shortcut navigasi di Beranda
    private fun setupClicks() {
        val goLogin = View.OnClickListener {
            startActivity(Intent(requireContext(), LoginActivity::class.java))
        }
        binding.btnHeaderMasuk.setOnClickListener(goLogin)
        binding.bannerGuestWaInfo.setOnClickListener(goLogin)

        binding.cardLevelJago.setOnClickListener {
            (activity as? BaseActivity)?.openCariLawanWithSkill(SkillLevel.JAGO)
        }
        binding.cardLevelSedang.setOnClickListener {
            (activity as? BaseActivity)?.openCariLawanWithSkill(SkillLevel.SEDANG)
        }
        binding.cardLevelPemula.setOnClickListener {
            (activity as? BaseActivity)?.openCariLawanWithSkill(SkillLevel.PEMULA)
        }

        binding.btnQuickCatatMatch.setOnClickListener {
            startActivity(Intent(requireContext(), TambahMatchActivity::class.java))
        }
        binding.btnQuickRiwayat.setOnClickListener {
            (activity as? BaseActivity)?.openTab(R.id.nav_riwayat)
        }

        binding.tvLihatSemua.setOnClickListener {
            if (SessionManager.isLoggedIn(requireContext())) {
                (activity as? BaseActivity)?.openTab(R.id.nav_cari)
            } else {
                (activity as? BaseActivity)?.openTab(R.id.nav_tim)
            }
        }
    }

    // Memuat data Beranda dari Supabase sesuai mode Guest atau Member
    private fun loadHomeData() {
        val isMember = SessionManager.isLoggedIn(requireContext())
        val myTeamId = SessionManager.getTeamId(requireContext())

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val allSummaries = TeamQueryHelper.getAllTeamSummaries()

                if (!isMember) {
                    // Tampilan Beranda Guest: ringkasan jumlah tim per level + rating tertinggi
                    binding.layoutGuestHeader.visibility = View.VISIBLE
                    binding.layoutMemberHeader.visibility = View.GONE
                    binding.layoutGuestLevels.visibility = View.VISIBLE
                    binding.layoutMemberQuickActions.visibility = View.GONE
                    binding.layoutPendingReview.visibility = View.GONE
                    binding.bannerGuestWaInfo.visibility = View.VISIBLE

                    binding.tvHeroTitle.text = "Cari lawan futsal\nyang seimbang"
                    binding.tvHeroSubtitle.visibility = View.VISIBLE
                    binding.tvHeroSubtitle.text = "Lihat katalog tanpa login. Nomor WA hanya untuk member."
                    binding.btnHeroAction.text = "Masuk atau daftar"
                    binding.btnHeroAction.setOnClickListener {
                        startActivity(Intent(requireContext(), LoginActivity::class.java))
                    }

                    val jagoCount = allSummaries.count { it.team.skillLevel == SkillLevel.JAGO }
                    val sedangCount = allSummaries.count { it.team.skillLevel == SkillLevel.SEDANG }
                    val pemulaCount = allSummaries.count { it.team.skillLevel == SkillLevel.PEMULA }
                    binding.tvCountJago.text = "$jagoCount tim"
                    binding.tvCountSedang.text = "$sedangCount tim"
                    binding.tvCountPemula.text = "$pemulaCount tim"

                    binding.tvSectionListTitle.text = "Rating tertinggi"
                    val topRated = allSummaries.sortedByDescending { it.averageRating }.take(3)
                    teamAdapter.updateData(topRated)
                } else {
                    // Tampilan Beranda Member: header tim, shortcut match, kartu perlu direview, dan rekomendasi lawan
                    binding.layoutGuestHeader.visibility = View.GONE
                    binding.layoutMemberHeader.visibility = View.VISIBLE
                    binding.layoutGuestLevels.visibility = View.GONE
                    binding.layoutMemberQuickActions.visibility = View.VISIBLE
                    binding.bannerGuestWaInfo.visibility = View.GONE

                    val myTeam = SupabaseRepository.getTeamById(myTeamId)
                    if (myTeam != null) {
                        AvatarHelper.bindTeamAvatar(
                            requireContext(),
                            myTeam.id,
                            myTeam.namaTim,
                            myTeam.fotoPath,
                            binding.ivMyTeamAvatar,
                            binding.tvMyTeamInitials
                        )
                        binding.tvMemberTeamName.text = myTeam.namaTim
                        AvatarHelper.bindSkillBadge(requireContext(), myTeam.skillLevel, binding.tvMemberSkillBadge)

                        binding.tvHeroTitle.text = "Cari lawan level\n${myTeam.skillLevel.label} minggu ini"
                        binding.tvHeroSubtitle.visibility = View.GONE
                        binding.btnHeroAction.text = "Cari lawan"
                        binding.btnHeroAction.setOnClickListener {
                            (activity as? BaseActivity)?.openCariLawanWithSkill(myTeam.skillLevel)
                        }

                        // Mengecek apakah ada pertandingan milik tim yang belum direview
                        val myMatches = SupabaseRepository.getMatchesForTeam(myTeam.id)
                        val pendingMatch = myMatches.firstOrNull { !it.sudahDiReview }
                        if (pendingMatch != null) {
                            val homeTeam = SupabaseRepository.getTeamById(pendingMatch.teamHomeId)
                            val awayTeam = SupabaseRepository.getTeamById(pendingMatch.teamAwayId)
                            if (homeTeam != null && awayTeam != null) {
                                binding.layoutPendingReview.visibility = View.VISIBLE
                                binding.tvPendingMatchTitle.text =
                                    "${homeTeam.namaTim} ${pendingMatch.skorHome} - ${pendingMatch.skorAway} ${awayTeam.namaTim}"
                                binding.tvPendingMatchMeta.text =
                                    "${FormatUtil.formatDateWithDay(pendingMatch.tanggal)} · ${pendingMatch.lokasi}"
                                binding.btnPendingIsiReview.setOnClickListener {
                                    val intent = Intent(requireContext(), FormReviewActivity::class.java)
                                    intent.putExtra(FormReviewActivity.EXTRA_MATCH_ID, pendingMatch.id)
                                    startActivity(intent)
                                }
                            } else {
                                binding.layoutPendingReview.visibility = View.GONE
                            }
                        } else {
                            binding.layoutPendingReview.visibility = View.GONE
                        }

                        // Menyaring rekomendasi lawan selevel terlebih dahulu, kemudian level berdekatan
                        binding.tvSectionListTitle.text = "Rekomendasi lawan"
                        val recommended = allSummaries
                            .filter { it.team.id != myTeam.id && myTeam.skillLevel.isSameOrAdjacent(it.team.skillLevel) }
                            .map { summary ->
                                val label = if (summary.team.skillLevel == myTeam.skillLevel) {
                                    "Level sama"
                                } else {
                                    "Level berdekatan"
                                }
                                summary.copy(matchLabel = label)
                            }
                            .sortedWith(
                                compareBy<TeamSummary> {
                                    if (it.team.skillLevel == myTeam.skillLevel) 0 else 1
                                }.thenByDescending { it.averageRating }
                            )
                            .take(4)

                        teamAdapter.updateData(recommended)
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(
                    requireContext(),
                    "Gagal memuat data Supabase: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    // Membersihkan adapter dan _binding saat view Fragment dihancurkan untuk mencegah memory leak
    override fun onDestroyView() {
        binding.rvHomeTeams.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
