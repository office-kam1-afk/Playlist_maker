package com.example.playlistmaker.presentation.library.playlists

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.playlistmaker.R
import com.google.android.material.button.MaterialButton
import org.koin.androidx.viewmodel.ext.android.viewModel

class PlaylistsFragment : Fragment() {
    private val viewModel: PlaylistsViewModel by viewModel()
    private lateinit var recyclerView: RecyclerView
    private lateinit var emptyPlaceholder: View
    private lateinit var adapter: PlaylistAdapter

    companion object {
        fun newInstance(): PlaylistsFragment = PlaylistsFragment()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? =
        inflater.inflate(R.layout.fragment_playlists, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        recyclerView = view.findViewById(R.id.playlistsRecyclerView)
        emptyPlaceholder = view.findViewById(R.id.emptyPlaceholder)
        val newPlaylistButton = view.findViewById<MaterialButton>(R.id.newPlaylistButton)

        adapter = PlaylistAdapter { playlist ->
            val bundle = Bundle().apply { putLong("playlistId", playlist.id) }
            findNavController().navigate(R.id.action_libraryFragment_to_playlistFragment, bundle)
        }
        recyclerView.layoutManager = GridLayoutManager(requireContext(), 2)
        recyclerView.adapter = adapter

        newPlaylistButton.setOnClickListener {
            findNavController().navigate(R.id.action_libraryFragment_to_createPlaylistFragment)
        }

        viewModel.screenState.observe(viewLifecycleOwner) { state ->
            when (state) {
                is PlaylistsScreenState.Empty -> {
                    emptyPlaceholder.visibility = View.VISIBLE
                    recyclerView.visibility = View.GONE
                }
                is PlaylistsScreenState.Content -> {
                    emptyPlaceholder.visibility = View.GONE
                    recyclerView.visibility = View.VISIBLE
                    adapter.submitList(state.playlists)
                }
            }
        }
    }
}