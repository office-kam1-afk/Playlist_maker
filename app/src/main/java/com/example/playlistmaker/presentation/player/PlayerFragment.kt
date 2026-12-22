package com.example.playlistmaker.presentation.player

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.res.ColorStateList
import android.os.Bundle
import android.os.IBinder
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.bumptech.glide.request.RequestOptions
import com.example.playlistmaker.R
import com.example.playlistmaker.data.service.AudioPlayerService
import com.example.playlistmaker.domain.entity.Track
import com.example.playlistmaker.domain.interactor.IAudioPlayer
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.button.MaterialButton
import org.koin.androidx.viewmodel.ext.android.viewModel
import java.util.Locale

class PlayerFragment : Fragment() {

    private val viewModel: PlayerViewModel by viewModel()

    private lateinit var playPauseButton: PlaybackButtonView
    private lateinit var favoriteButton: ImageView
    private lateinit var addToPlaylistButton: ImageView
    private lateinit var progressText: TextView
    private lateinit var coverImage: ImageView
    private lateinit var trackNameText: TextView
    private lateinit var artistNameText: TextView
    private lateinit var durationValue: TextView
    private lateinit var albumLabel: TextView
    private lateinit var albumValue: TextView
    private lateinit var yearLabel: TextView
    private lateinit var yearValue: TextView
    private lateinit var genreLabel: TextView
    private lateinit var genreValue: TextView
    private lateinit var countryLabel: TextView
    private lateinit var countryValue: TextView
    private var overlay: View? = null
    private var bottomSheet: LinearLayout? = null
    private var bottomSheetBehavior: BottomSheetBehavior<LinearLayout>? = null
    private var playlistsRecyclerView: RecyclerView? = null
    private var newPlaylistButton: MaterialButton? = null
    private var playlistBottomSheetAdapter: PlaylistBottomSheetAdapter? = null


    private var audioPlayer: IAudioPlayer? = null
    private var serviceBound = false

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as AudioPlayerService.AudioPlayerBinder
            audioPlayer = binder.getService()
            serviceBound = true
            viewModel.setAudioPlayer(audioPlayer!!)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            audioPlayer = null
            serviceBound = false
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_player, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initViews(view)
        initToolbar(view)
        initListeners()
        setupBottomSheet()
        observeViewModel()
        observePlaylists()
        bindAudioService()
        viewModel.initTrack(getTrackFromArgs())
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForeground()
    }

    override fun onStop() {
        super.onStop()
        viewModel.onAppBackground()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        unbindAudioService()
    }

       private fun bindAudioService() {
        val intent = Intent(requireContext(), AudioPlayerService::class.java).apply {
            val track = getTrackFromArgs()
            putExtra(AudioPlayerService.EXTRA_TRACK_ID, track.trackId ?: 0L)
            putExtra(AudioPlayerService.EXTRA_TRACK_NAME, track.trackName)
            putExtra(AudioPlayerService.EXTRA_ARTIST_NAME, track.artistName)
            putExtra(AudioPlayerService.EXTRA_PREVIEW_URL, track.previewUrl)
        }
        requireContext().bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
    }

    private fun unbindAudioService() {
        if (serviceBound) {
            requireContext().unbindService(serviceConnection)
            serviceBound = false
            audioPlayer = null
        }
    }


    private fun initViews(view: View) {
        playPauseButton = view.findViewById(R.id.play_pause_button)
        favoriteButton = view.findViewById(R.id.favorite_button)
        addToPlaylistButton = view.findViewById(R.id.add_to_playlist)
        progressText = view.findViewById(R.id.progress_text)
        coverImage = view.findViewById(R.id.cover_image)
        trackNameText = view.findViewById(R.id.track_name)
        artistNameText = view.findViewById(R.id.artist_name)
        durationValue = view.findViewById(R.id.duration_value)
        albumLabel = view.findViewById(R.id.album_label)
        albumValue = view.findViewById(R.id.album_name)
        yearLabel = view.findViewById(R.id.year_label)
        yearValue = view.findViewById(R.id.year_text)
        genreLabel = view.findViewById(R.id.genre_label)
        genreValue = view.findViewById(R.id.genre_text)
        countryLabel = view.findViewById(R.id.country_label)
        countryValue = view.findViewById(R.id.country_text)
        overlay = view.findViewById(R.id.overlay)
        bottomSheet = view.findViewById(R.id.playlistsBottomSheet)
        playlistsRecyclerView = view.findViewById(R.id.playlistsRecyclerView)
        newPlaylistButton = view.findViewById(R.id.newPlaylistBottomSheetButton)
    }

    private fun initToolbar(view: View) {
        val toolbar = view.findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
    }

    private fun initListeners() {
        playPauseButton.setOnClickListener { viewModel.onPlayPauseClicked() }
        favoriteButton.setOnClickListener { viewModel.onFavoriteClicked() }
        addToPlaylistButton.setOnClickListener { togglePlaylistSheet() }
        newPlaylistButton?.setOnClickListener {
            bottomSheetBehavior?.state = BottomSheetBehavior.STATE_HIDDEN
            findNavController().navigate(R.id.action_playerFragment_to_createPlaylistFragment)
        }
    }

    private fun setupBottomSheet() {
        val sheet = bottomSheet ?: return
        val recyclerView = playlistsRecyclerView ?: return
        playlistBottomSheetAdapter = PlaylistBottomSheetAdapter { playlist ->
            viewModel.addTrackToPlaylist(playlist)
        }
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = playlistBottomSheetAdapter
        bottomSheetBehavior = BottomSheetBehavior.from(sheet).apply {
            state = BottomSheetBehavior.STATE_HIDDEN
        }
        bottomSheetBehavior?.addBottomSheetCallback(
            object : BottomSheetBehavior.BottomSheetCallback() {
                override fun onStateChanged(bottomSheet: View, newState: Int) {
                    when (newState) {
                        BottomSheetBehavior.STATE_HIDDEN -> overlay?.visibility = View.GONE
                        else -> overlay?.visibility = View.VISIBLE
                    }
                }

                override fun onSlide(bottomSheet: View, slideOffset: Float) {
                    overlay?.alpha = slideOffset.coerceIn(0f, 1f)
                }
            }
        )
    }

    private fun togglePlaylistSheet() {
        val behavior = bottomSheetBehavior ?: return
        behavior.state = if (behavior.state == BottomSheetBehavior.STATE_HIDDEN) {
            BottomSheetBehavior.STATE_EXPANDED
        } else {
            BottomSheetBehavior.STATE_HIDDEN
        }
    }

    private fun observeViewModel() {
        viewModel.screenState.observe(viewLifecycleOwner) { state ->
            state.errorMessage?.let {
                Toast.makeText(requireContext(), it, Toast.LENGTH_SHORT).show()
            }
            if (state.isTrackLoaded && state.track != null) renderTrackInfo(state.track)
            playPauseButton.setPlaying(state.isPlaying)
            progressText.text = state.progressText
            if (state.isFavorite) {
                favoriteButton.setImageResource(R.drawable.ic_like_on)
                favoriteButton.imageTintList = null
            } else {
                favoriteButton.setImageResource(R.drawable.ic_like)
                favoriteButton.imageTintList = ColorStateList.valueOf(
                    themeColor(com.google.android.material.R.attr.colorOnSurface)
                )
            }
        }
    }

    private fun observePlaylists() {
        viewModel.playlists.observe(viewLifecycleOwner) { playlists ->
            playlistBottomSheetAdapter?.submitList(playlists)
        }
        viewModel.playlistAddResult.observe(viewLifecycleOwner) { result ->
            if (result == null) return@observe
            when (result) {
                is PlaylistAddResult.Added -> {
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.added_to_playlist, result.playlistName),
                        Toast.LENGTH_SHORT
                    ).show()
                    bottomSheetBehavior?.state = BottomSheetBehavior.STATE_HIDDEN
                }
                is PlaylistAddResult.AlreadyAdded -> {
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.already_in_playlist, result.playlistName),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            viewModel.consumePlaylistAddResult()
        }
    }

    private fun themeColor(attr: Int): Int {
        val typedValue = TypedValue()
        requireContext().theme.resolveAttribute(attr, typedValue, true)
        return typedValue.data
    }

    private fun renderTrackInfo(track: Track) {
        trackNameText.text = track.trackName
        artistNameText.text = track.artistName
        val totalSeconds = track.trackTimeMillis?.div(1000) ?: 0
        durationValue.text = String.format(
            Locale.getDefault(),
            "%02d:%02d",
            totalSeconds / 60,
            totalSeconds % 60
        )
        loadCover(track.artworkUrl100)
        setupOptionalField(albumLabel, albumValue, track.collectionName)
        setupYearField(yearLabel, yearValue, track.releaseDate)
        setupOptionalField(genreLabel, genreValue, track.primaryGenreName)
        setupOptionalField(countryLabel, countryValue, track.country)
    }

    private fun loadCover(artworkUrl: String?) {
        if (!artworkUrl.isNullOrEmpty()) {
            Glide.with(this)
                .load(artworkUrl.replace("100x100bb.jpg", "512x512bb.jpg"))
                .diskCacheStrategy(DiskCacheStrategy.DATA)
                .placeholder(R.drawable.ic_placeholder)
                .error(R.drawable.ic_placeholder)
                .centerCrop()
                .override(512, 512)
                .apply(RequestOptions().transform(RoundedCorners(8)))
                .into(coverImage)
        } else {
            coverImage.setImageResource(R.drawable.ic_placeholder)
        }
    }

    private fun setupOptionalField(label: TextView, value: TextView, text: String?) {
        if (!text.isNullOrEmpty()) {
            value.text = text
            label.visibility = View.VISIBLE
            value.visibility = View.VISIBLE
        } else {
            label.visibility = View.GONE
            value.visibility = View.GONE
        }
    }

    private fun setupYearField(label: TextView, value: TextView, releaseDate: String?) {
        if (!releaseDate.isNullOrEmpty() && releaseDate.length >= 4) {
            value.text = releaseDate.substring(0, 4)
            label.visibility = View.VISIBLE
            value.visibility = View.VISIBLE
        } else {
            label.visibility = View.GONE
            value.visibility = View.GONE
        }
    }

    private fun getTrackFromArgs(): Track {
        val args = requireArguments()
        return Track(
            trackId = args.getLong("trackId", 0L),
            trackName = args.getString("trackName"),
            artistName = args.getString("artistName"),
            trackTimeMillis = args.getLong("trackTimeMillis", 0L),
            artworkUrl100 = args.getString("artworkUrl100"),
            collectionName = args.getString("collectionName"),
            releaseDate = args.getString("releaseDate"),
            primaryGenreName = args.getString("primaryGenreName"),
            country = args.getString("country"),
            previewUrl = args.getString("previewUrl")
        )
    }
}