package com.example.playlistmaker.presentation.createplaylist

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.widget.Toolbar
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.example.playlistmaker.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import org.koin.androidx.viewmodel.ext.android.viewModel

class CreatePlaylistFragment : Fragment() {

    private val viewModel: CreatePlaylistViewModel by viewModel()

    private lateinit var coverContainer: View
    private lateinit var coverPlaceholder: View
    private lateinit var coverImage: View
    private lateinit var nameInput: TextInputEditText
    private lateinit var descriptionInput: TextInputEditText
    private lateinit var createButton: MaterialButton

    private val photoPickerLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.onCoverPicked(uri.toString())
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(R.layout.fragment_create_playlist, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        initViews(view)
        restoreState()
        initListeners()
        observeViewModel()
        setupBackHandling()
    }

    private fun initViews(view: View) {
        val toolbar = view.findViewById<Toolbar>(R.id.toolbar)
        toolbar.setNavigationOnClickListener { handleBack() }

        coverContainer = view.findViewById(R.id.coverContainer)
        coverPlaceholder = view.findViewById(R.id.coverPlaceholder)
        coverImage = view.findViewById(R.id.coverImage)
        nameInput = view.findViewById(R.id.nameInput)
        descriptionInput = view.findViewById(R.id.descriptionInput)
        createButton = view.findViewById(R.id.createButton)
    }

    private fun restoreState() {
        val s = viewModel.state.value ?: return
        nameInput.setText(s.name)
        descriptionInput.setText(s.description)
        renderCover(s.coverUri)
        updateCreateButtonEnabled()
    }

    private fun initListeners() {
        coverContainer.setOnClickListener {
            photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        nameInput.doAfterTextChangedCompat { text ->
            viewModel.onNameChanged(text)
            updateCreateButtonEnabled()
        }
        descriptionInput.doAfterTextChangedCompat { text ->
            viewModel.onDescriptionChanged(text)
        }

        createButton.setOnClickListener {
            if (viewModel.isCreateEnabled()) viewModel.createPlaylist()
        }
    }

    private fun observeViewModel() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            renderCover(state.coverUri)
        }

        viewModel.isCreated.observe(viewLifecycleOwner) { created ->
            if (created) {
                val name = viewModel.getCreatedName()
                Toast.makeText(
                    requireContext(),
                    getString(R.string.playlist_created_toast, name),
                    Toast.LENGTH_SHORT
                ).show()
                viewModel.resetCreated()
                findNavController().navigateUp()
            }
        }
    }

    private fun renderCover(uri: String?) {
        if (uri != null) {
            Glide.with(this)
                .load(uri)
                .centerCrop()
                .into(coverImage as android.widget.ImageView)
            coverImage.visibility = View.VISIBLE
            coverPlaceholder.visibility = View.GONE
        } else {
            coverImage.visibility = View.GONE
            coverPlaceholder.visibility = View.VISIBLE
        }
    }

    private fun updateCreateButtonEnabled() {
        createButton.isEnabled = viewModel.isCreateEnabled()
    }

    private fun setupBackHandling() {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = handleBack()
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, callback)
    }

    private fun handleBack() {
        if (viewModel.isDirty) {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.finish_creation_title)
                .setMessage(R.string.finish_creation_message)
                .setNegativeButton(R.string.cancel) { dialog, _ -> dialog.dismiss() }
                .setPositiveButton(R.string.finish) { _, _ ->
                    findNavController().navigateUp()
                }
                .show()
        } else {
            findNavController().navigateUp()
        }
    }
}

private inline fun TextInputEditText.doAfterTextChangedCompat(
    crossinline action: (String) -> Unit
) {
    addTextChangedListener(object : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        override fun afterTextChanged(s: android.text.Editable?) {
            action(s?.toString().orEmpty())
        }
    })
}