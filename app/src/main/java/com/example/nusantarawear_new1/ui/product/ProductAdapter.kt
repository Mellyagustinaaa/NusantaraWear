package com.example.nusantarawear_new1.ui.product

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.nusantarawear_new1.data.model.Product
import com.example.nusantarawear_new1.databinding.ItemProductBinding
import com.example.nusantarawear_new1.databinding.ItemProductHorizontalBinding
import com.example.nusantarawear_new1.utils.FormatUtils
import com.example.nusantarawear_new1.utils.MicroInteractions
import com.example.nusantarawear_new1.utils.SessionManager

class ProductAdapter(
    private val isHorizontal: Boolean = false,
    private val isSeller: Boolean = SessionManager.isSeller(),
    private val onItemClick: (Product) -> Unit,
    private val onEditClick: ((Product) -> Unit)? = null,
    private val onDeleteClick: ((Product) -> Unit)? = null
) : ListAdapter<Product, RecyclerView.ViewHolder>(ProductDiffCallback()) {

    override fun getItemViewType(position: Int): Int {
        return if (isHorizontal) VIEW_TYPE_HORIZONTAL else VIEW_TYPE_GRID
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == VIEW_TYPE_HORIZONTAL) {
            val binding = ItemProductHorizontalBinding.inflate(inflater, parent, false)
            MicroInteractions.applyCardTouchFeedback(binding.cardProductHorizontal)
            HorizontalProductViewHolder(binding)
        } else {
            val binding = ItemProductBinding.inflate(inflater, parent, false)
            MicroInteractions.applyCardTouchFeedback(binding.cardProductItem)
            MicroInteractions.applyButtonPressAnimation(binding.btnItemEdit, binding.btnItemDelete)
            GridProductViewHolder(binding)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val product = getItem(position)
        when (holder) {
            is GridProductViewHolder -> holder.bind(product)
            is HorizontalProductViewHolder -> holder.bind(product)
        }
    }

    inner class GridProductViewHolder(
        private val binding: ItemProductBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(product: Product) {
            binding.tvProductName.text = product.namaProduk
            binding.tvProductCategory.text = product.resolvedIsland
            binding.tvProductPrice.text = FormatUtils.formatRupiah(product.harga)
            val stockLabel = if (product.stok > 0) "Stok: ${product.stok}" else "Stok Habis"
            val origin = product.resolvedAsalDaerah
            binding.tvProductStock.text = if (origin.isNotBlank()) {
                "$origin • $stockLabel"
            } else {
                stockLabel
            }

            val placeholderRes = FormatUtils.getCategoryPlaceholderRes(
                product.kategori,
                product.imageUrl,
                product.namaProduk
            )
            if (FormatUtils.isRemoteOrLocalUri(product.imageUrl)) {
                Glide.with(binding.ivProductImage.context)
                    .load(FormatUtils.buildGlideModel(product.imageUrl))
                    .placeholder(placeholderRes)
                    .error(placeholderRes)
                    .centerCrop()
                    .into(binding.ivProductImage)
            } else {
                binding.ivProductImage.setImageResource(placeholderRes)
            }

            // RBAC: Sembunyikan tombol Ubah & Hapus jika pengguna adalah Pembeli
            val actionsVisibility = if (isSeller) View.VISIBLE else View.GONE
            binding.dividerItemActions.visibility = actionsVisibility
            binding.layoutItemActions.visibility = actionsVisibility

            binding.cardProductItem.setOnClickListener {
                onItemClick(product)
            }
            binding.btnItemEdit.setOnClickListener {
                onEditClick?.invoke(product)
            }
            binding.btnItemDelete.setOnClickListener {
                onDeleteClick?.invoke(product)
            }
        }
    }

    inner class HorizontalProductViewHolder(
        private val binding: ItemProductHorizontalBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(product: Product) {
            binding.tvProductName.text = product.namaProduk
            binding.tvProductCategory.text = product.resolvedIsland
            binding.tvProductPrice.text = FormatUtils.formatRupiah(product.harga)
            val stockLabel = if (product.stok > 0) "Stok: ${product.stok}" else "Stok Habis"
            val origin = product.resolvedAsalDaerah
            binding.tvProductStock.text = if (origin.isNotBlank()) {
                "$origin • $stockLabel"
            } else {
                stockLabel
            }

            val placeholderRes = FormatUtils.getCategoryPlaceholderRes(
                product.kategori,
                product.imageUrl,
                product.namaProduk
            )
            if (FormatUtils.isRemoteOrLocalUri(product.imageUrl)) {
                Glide.with(binding.ivProductImage.context)
                    .load(FormatUtils.buildGlideModel(product.imageUrl))
                    .placeholder(placeholderRes)
                    .error(placeholderRes)
                    .centerCrop()
                    .into(binding.ivProductImage)
            } else {
                binding.ivProductImage.setImageResource(placeholderRes)
            }

            binding.cardProductHorizontal.setOnClickListener {
                onItemClick(product)
            }
        }
    }

    class ProductDiffCallback : DiffUtil.ItemCallback<Product>() {
        override fun areItemsTheSame(oldItem: Product, newItem: Product): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Product, newItem: Product): Boolean {
            return oldItem == newItem
        }
    }

    companion object {
        private const val VIEW_TYPE_GRID = 0
        private const val VIEW_TYPE_HORIZONTAL = 1
    }
}
