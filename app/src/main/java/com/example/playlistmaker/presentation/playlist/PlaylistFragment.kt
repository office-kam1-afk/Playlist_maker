package com.example.playlistmaker.presentation.playlist

import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.core.content.ContextCompat
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.Toolbar
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.playlistmaker.R
import com.example.playlistmaker.domain.entity.Playlist
import com.example.playlistmaker.domain.entity.Track
import com.example.playlistmaker.presentation.search.TrackAdapter
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.io.File
import org.koin.androidx.viewmodel.ext.android.viewModel

class PlaylistFragment : Fragment() {

    private val viewModel: PlaylistViewModel by viewModel()

    private lateinit var contentScroll: ScrollView
    private lateinit var coverImage: ImageView
    private lateinit var playlistName: TextView
    private lateinit var playlistDescription: TextView
    private lateinit var playlistDurationCount: TextView
    private lateinit var shareButton: ImageView
    private lateinit var menuButton: ImageView
    private lateinit var tracksRecyclerView: RecyclerView
    private lateinit var emptyTracksText: TextView
    private lateinit var overlay: View
    private lateinit var menuBottomSheet: LinearLayout
    private lateinit var menuCover: ImageView
    private lateinit var menuName: TextView
    private lateinit var menuCount: TextView

    private var tracksBehavior: BottomSheetBehavior<LinearLayout>? = null
    private var menuBehavior: BottomSheetBehavior<LinearLayout>? = null
    private var tracksAdapter: TrackAdapter? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_playlist, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initViews(view)
        adaptToScreen()
        initListeners()
        setupMenuSheet()
        observe()
        viewModel.loadPlaylist(arguments?.getLong(ARG_PLAYLIST_ID) ?: 0L)
    }

    private fun initViews(view: View) {
        val toolbar = view.findViewById<Toolbar>(R.id.toolbar)
        toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        // Гарантированно чёрная стрелка в обеих темах
        toolbar.navigationIcon?.mutate()?.setTint(
            ContextCompat.getColor(requireContext(), R.color.black)
        )
        contentScroll = view.findViewById(R.id.contentScroll)
        coverImage = view.findViewById(R.id.coverImage)
        playlistName = view.findViewById(R.id.playlistName)
        playlistDescription = view.findViewById(R.id.playlistDescription)
        playlistDurationCount = view.findViewById(R.id.playlistDurationCount)
        shareButton = view.findViewById(R.id.shareButton)
        menuButton = view.findViewById(R.id.menuButton)
        tracksRecyclerView = view.findViewById(R.id.tracksRecyclerView)
        emptyTracksText = view.findViewById(R.id.emptyTracksText)
        overlay = view.findViewById(R.id.overlay)
        menuBottomSheet = view.findViewById(R.id.menuBottomSheet)
        menuCover = view.findViewById(R.id.menuCover)
        menuName = view.findViewById(R.id.menuPlaylistName)
        menuCount = view.findViewById(R.id.menuPlaylistCount)

        tracksAdapter = TrackAdapter(
            onTrackClick = { openPlayer(it) },
            onTrackLongClick = { showDeleteTrackDialog(it) }
        )
        tracksRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        tracksRecyclerView.adapter = tracksAdapter

        tracksBehavior =
            BottomSheetBehavior.from(view.findViewById<LinearLayout>(R.id.tracksBottomSheet)).apply {
                isHideable = false
                state = BottomSheetBehavior.STATE_COLLAPSED
            }
    }

    private fun adaptToScreen() {
        val dm = resources.displayMetrics
        val coverSize = minOf(dm.widthPixels - dpToPx(32f), (dm.heightPixels * 0.35f).toInt())
        coverImage.layoutParams = coverImage.layoutParams.apply { height = coverSize }
        coverImage.requestLayout()

        val peek = (dm.heightPixels * 0.32f).toInt()
        tracksBehavior?.peekHeight = peek
        contentScroll.setPadding(0, 0, 0, peek)
    }

    private fun dpToPx(dp: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics).toInt()

    private fun initListeners() {
        shareButton.setOnClickListener { viewModel.onShareClicked() }
        menuButton.setOnClickListener { toggleMenu() }
        overlay.setOnClickListener { menuBehavior?.state = BottomSheetBehavior.STATE_HIDDEN }
    }

    private fun setupMenuSheet() {
        menuBehavior = BottomSheetBehavior.from(menuBottomSheet).apply {
            isHideable = true
            state = BottomSheetBehavior.STATE_HIDDEN
        }
        menuBehavior?.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(bottomSheet: View, newState: Int) {
                overlay.visibility =
                    if (newState == BottomSheetBehavior.STATE_HIDDEN) View.GONE else View.VISIBLE
            }

            override fun onSlide(bottomSheet: View, slideOffset: Float) {
                overlay.alpha = slideOffset.coerceIn(0f, 1f)
            }
        })
        view?.findViewById<View>(R.id.menuShare)?.setOnClickListener {
            menuBehavior?.state = BottomSheetBehavior.STATE_HIDDEN
            viewModel.onShareClicked()
        }
        view?.findViewById<View>(R.id.menuEdit)?.setOnClickListener {
            menuBehavior?.state = BottomSheetBehavior.STATE_HIDDEN
            viewModel.onEditClicked()
        }
        view?.findViewById<View>(R.id.menuDelete)?.setOnClickListener {
            menuBehavior?.state = BottomSheetBehavior.STATE_HIDDEN
            showDeletePlaylistDialog()
        }
    }

    private fun toggleMenu() {
        val b = menuBehavior ?: return
        b.state = if (b.state == BottomSheetBehavior.STATE_HIDDEN) {
            BottomSheetBehavior.STATE_EXPANDED
        } else {
            BottomSheetBehavior.STATE_HIDDEN
        }
    }

    private fun observe() {
        viewModel.state.observe(viewLifecycleOwner) { s ->
            when (s) {
                is PlaylistScreenState.Loading -> Unit
                is PlaylistScreenState.Content -> render(s.playlist, s.tracks)
                is PlaylistScreenState.Error ->
                    Toast.makeText(requireContext(), "Плейлист не найден", Toast.LENGTH_SHORT).show()
            }
        }
        viewModel.event.observe(viewLifecycleOwner) { e ->
            when (e) {
                null -> Unit
                is PlaylistEvent.Share -> {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, e.text)
                    }
                    startActivity(Intent.createChooser(intent, getString(R.string.share_app)))
                }
                is PlaylistEvent.ShareEmpty ->
                    Toast.makeText(
                        requireContext(),
                        "В этом плейлисте нет списка треков, которым можно поделиться",
                        Toast.LENGTH_SHORT
                    ).show()
                is PlaylistEvent.Edit -> {
                    val b = Bundle().apply {
                        putLong("playlistId", e.playlist.id)
                        putString("playlistName", e.playlist.name)
                        putString("playlistDescription", e.playlist.description)
                        putString("playlistCoverPath", e.playlist.coverPath)
                    }
                    findNavController().navigate(
                        R.id.action_playlistFragment_to_createPlaylistFragment, b
                    )
                }
                is PlaylistEvent.Back -> findNavController().navigateUp()
            }
            if (e != null) viewModel.consumeEvent()
        }
    }

    private fun render(p: Playlist, tracks: List<Track>) {
        playlistName.text = p.name
        if (p.description.isNullOrEmpty()) {
            playlistDescription.visibility = View.GONE
        } else {
            playlistDescription.text = p.description
            playlistDescription.visibility = View.VISIBLE
        }

        val minutes = PlaylistViewModel.formatTotalMinutes(tracks)
        val countText = resources.getQuantityString(R.plurals.tracks_count, tracks.size, tracks.size)
        playlistDurationCount.text = "$minutes минут • $countText"

        if (p.coverPath != null) {
            coverImage.scaleType = ImageView.ScaleType.CENTER_CROP
            Glide.with(this).load(File(p.coverPath)).centerCrop()
                .placeholder(R.drawable.ic_playlist_cover_placeholder)
                .error(R.drawable.ic_playlist_cover_placeholder)
                .into(coverImage)
        } else {
            coverImage.scaleType = ImageView.ScaleType.CENTER_INSIDE
            coverImage.setImageResource(R.drawable.ic_playlist_cover_placeholder)
        }

        menuName.text = p.name
        menuCount.text = countText
        if (p.coverPath != null) {
            menuCover.scaleType = ImageView.ScaleType.CENTER_CROP
            Glide.with(this).load(File(p.coverPath)).centerCrop()
                .placeholder(R.drawable.ic_playlist_cover_placeholder).into(menuCover)
        } else {
            menuCover.scaleType = ImageView.ScaleType.CENTER_INSIDE
            menuCover.setImageResource(R.drawable.ic_playlist_cover_placeholder)
        }

        if (tracks.isEmpty()) {
            emptyTracksText.visibility = View.VISIBLE
            tracksRecyclerView.visibility = View.GONE
        } else {
            emptyTracksText.visibility = View.GONE
            tracksRecyclerView.visibility = View.VISIBLE
            tracksAdapter?.submitList(tracks)
        }
    }

    private fun openPlayer(t: Track) {
        val b = Bundle().apply {
            putLong("trackId", t.trackId ?: 0L)
            putString("trackName", t.trackName)
            putString("artistName", t.artistName)
            putLong("trackTimeMillis", t.trackTimeMillis ?: 0L)
            putString("artworkUrl100", t.artworkUrl100)
            putString("collectionName", t.collectionName)
            putString("releaseDate", t.releaseDate)
            putString("primaryGenreName", t.primaryGenreName)
            putString("country", t.country)
            putString("previewUrl", t.previewUrl)
        }
        findNavController().navigate(R.id.action_playlistFragment_to_playerFragment, b)
    }

    /** ИСПРАВЛЕНИЕ: оверлей R.style.PlaylistMaker_Dialog даёт белую карточку и чёрный текст в любой теме. */
    private fun showDeleteTrackDialog(t: Track) {
        val dialog = MaterialAlertDialogBuilder(requireContext(), R.style.PlaylistMaker_Dialog)
            .setMessage("Хотите удалить трек?")
            .setNegativeButton("НЕТ") { d, _ -> d.dismiss() }
            .setPositiveButton("ДА") { _, _ -> viewModel.removeTrack(t) }
            .show()
        dialog.window?.setDimAmount(DIALOG_DIM)
    }

    /** Диалог удаления плейлиста — в том же светлом стиле. */
    private fun showDeletePlaylistDialog() {
        val dialog = MaterialAlertDialogBuilder(requireContext(), R.style.PlaylistMaker_Dialog)
            .setTitle("Удалить плейлист")
            .setMessage("Вы уверены, что хотите удалить этот плейлист?")
            .setNegativeButton("Отмена") { d, _ -> d.dismiss() }
            .setPositiveButton("Удалить") { _, _ -> viewModel.deletePlaylist() }
            .show()
        dialog.window?.setDimAmount(DIALOG_DIM)
    }

    companion object {
        private const val ARG_PLAYLIST_ID = "playlistId"
        private const val DIALOG_DIM = 0.4f
    }
}