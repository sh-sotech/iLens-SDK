package com.okra.lisbondemo.ui.pic

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.provider.MediaStore
import android.text.TextUtils
import android.util.Log
import androidx.recyclerview.widget.GridLayoutManager
import com.inuker.bluetooth.library.Constants
import com.inuker.bluetooth.library.channel.CRC16
import com.inuker.bluetooth.library.connect.response.BleMtuResponse
import com.okra.lisbondemo.App
import com.okra.lisbondemo.ClientManager
import com.okra.lisbondemo.base.BaseActivity
import com.okra.lisbondemo.bean.Media
import com.okra.lisbondemo.constant.GlobalConfig
import com.okra.lisbondemo.databinding.ActivityPicturesBinding
import com.okra.lisbondemo.ui.adapter.PicAdapter
import com.okra.lisbondemo.utils.HexUtil
import com.okra.lisbondemo.utils.IlensUtils
import com.okra.lisbondemo.utils.MD5Utils
import com.okra.lisbondemo.utils.OnItemClickedListener
import com.okra.lisbondemo.utils.ThreadUtils
import com.okra.lisbondemo.utils.clickWithTrigger
import com.xuexiang.xui.widget.dialog.LoadingDialog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class PicturesActivity : BaseActivity() {
    private val mBinding by lazy { ActivityPicturesBinding.inflate(layoutInflater) }
    private var mtu = 256
    private val waitDialog by lazy { LoadingDialog(this@PicturesActivity).apply {
        updateMessage("sending...")
    } }

    private val adapter by lazy {
        PicAdapter(
            this,
            arrayListOf<Media>(),
            PicAdapter.PIC_LIST
        )
    }
    
    private var mediaData = arrayListOf<Media>()
    private var sendPicStatus = SendPicStatus.DEFAULT
    private var bundleStart = false
    
    enum class SendPicStatus{
        DEFAULT,
        SENDING,
        SEND_FINISH,
        SEND_FAILED
    }

    override fun observeViewModel() {
        // ViewModelは不要 - 削除済み
        // ViewModel is not needed - already removed
        // ViewModel不需要 - 已删除
    }

    override fun initViewBinding() {
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(mBinding.root)
        mBinding.apply {

            btnClear.clickWithTrigger {
                sendClearCmd()
            }
            // 画像
            // Image
            // 图片
            rvImg.layoutManager = GridLayoutManager(this@PicturesActivity, 3)
            adapter.setOnItemClickListener(object :OnItemClickedListener<Media>{
                override fun onItemClicked(position: Int, data: Media) {
                    Log.d("iLensDemo", "Picture clicked at position $position: ${data.url}")
                    setSendPicStatus(SendPicStatus.SENDING)
                    doSendPic(data)
                }

            })
            rvImg.adapter = adapter
        }
        Log.d("iLensDemo", "Activity created, loading pictures...")
        getAllPics(this, false)

        Log.d("iLensDemo", "Clearing BLE request queue for MAC: ${IlensUtils.getMac()}")
        ClientManager.getClient().clearRequest(IlensUtils.getMac(),512)
        ClientManager.getClient().requestMtu(mMac, 512, object : BleMtuResponse {
            override fun onResponse(code: Int, data: Int) {
                if (code == Constants.REQUEST_SUCCESS) {
                    mtu = data
                    Timber.d("request mtu success mtu: $data ")
                } else if (code == Constants.REQUEST_FAILED) {
                    Timber.d("request mtu failed mtu: $data")
                }
            }
        })
    }


    override fun onDestroy() {
        super.onDestroy()
        if (waitDialog.isShowing){
            waitDialog.dismiss()
        }
    }
    
    private fun setSendPicStatus(status: SendPicStatus) {
        Log.d("iLensDemo", "setSendPicStatus: $sendPicStatus -> $status")
        sendPicStatus = status
        when(status){
            SendPicStatus.SENDING->{
                Log.d("iLensDemo", "Status SENDING - showing dialog")
                if (!waitDialog.isShowing){
                    waitDialog.show()
                }
            }
            SendPicStatus.SEND_FINISH -> {
                Log.d("iLensDemo", "Status SEND_FINISH - dismissing dialog")
                if (waitDialog.isShowing){
                    waitDialog.dismiss()
                }
            }
            SendPicStatus.SEND_FAILED -> {
                Log.e("iLensDemo", "Status SEND_FAILED - dismissing dialog")
                if (waitDialog.isShowing){
                    waitDialog.dismiss()
                }
            }
            else -> {
                Log.d("iLensDemo", "Status $status - dismissing dialog")
                if (waitDialog.isShowing){
                    waitDialog.dismiss()
                }
            }
        }
    }
    
    private fun updateMediaData(data: ArrayList<Media>) {
        mediaData = data
        if (data.size > 0) {
            adapter.data = data
            adapter.notifyDataSetChanged()
        }
    }

    fun doSendPic(data: Media) {
        Log.d("iLensDemo", "doSendPic started for: ${data.url}")
        setSendPicStatus(SendPicStatus.SENDING)
        ThreadUtils.getCachedPool().execute {
            Log.d("iLensDemo", "doSendPic execution thread started")
            var bitmap: Bitmap? = null
            try {
                val uri = android.net.Uri.parse(data.url)
                val scheme = uri.scheme

                // 画像読み込み用のInputStreamを取得するヘルパー関数
                // Helper function to get InputStream for image loading
                // 获取用于加载图片的InputStream的辅助函数
                fun openImageStream(): java.io.InputStream? {
                    return if (scheme == "file") {
                        // file:// URIの場合は直接FileInputStreamを使用
                        // For file:// URI, use FileInputStream directly
                        // 对于file:// URI，直接使用FileInputStream
                        val path = uri.path
                        if (path != null) {
                            java.io.FileInputStream(java.io.File(path))
                        } else {
                            App.INSTANCE.contentResolver.openInputStream(uri)
                        }
                    } else {
                        // content:// URIの場合はContentResolverを使用
                        // For content:// URI, use ContentResolver
                        // 对于content:// URI，使用ContentResolver
                        App.INSTANCE.contentResolver.openInputStream(uri)
                    }
                }

                // BitmapFactoryを使用して画像をデコードし、適切なサイズ調整を実行
                // Decode image using BitmapFactory and perform appropriate size adjustment
                // 使用BitmapFactory解码图片并执行适当的尺寸调整
                val options = BitmapFactory.Options().apply {
                    inJustDecodeBounds = true
                }
                val firstStream = openImageStream()
                BitmapFactory.decodeStream(firstStream, null, options)
                firstStream?.close()

                // 適切な縮小比率を計算
                // Calculate appropriate downscaling ratio
                // 计算适当的缩小比例
                val sampleSize = calculateSampleSize(options, 624, 405)

                // 入力ストリームを再度開いて実際に画像を読み込み
                // Reopen input stream and actually load the image
                // 重新打开输入流并实际加载图片
                val secondInputStream = openImageStream()
                val loadOptions = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inJustDecodeBounds = false
                }
                bitmap = BitmapFactory.decodeStream(secondInputStream, null, loadOptions)
                secondInputStream?.close()

                // 精密なサイズが必要な場合は再度スケーリング
                // Scale again if precise size is needed
                // 如果需要精确尺寸则再次缩放
                if (bitmap != null && (bitmap.width > 624 || bitmap.height > 405)) {
                    val scaledBitmap = Bitmap.createScaledBitmap(bitmap, 624, 405, true)
                    if (scaledBitmap != bitmap) {
                        bitmap.recycle()
                        bitmap = scaledBitmap
                    }
                }
            } catch (e: Exception) {
                Log.e("iLensDemo", "doSendPic: Error loading bitmap from URI: ${e.message}")
                e.printStackTrace()
            }
            
            if (bitmap == null) {
                Log.e("iLensDemo", "doSendPic: Failed to get bitmap from ${data.url}")
                setSendPicStatus(SendPicStatus.SEND_FAILED)
                return@execute
            }
            
            Log.d("iLensDemo", "Bitmap loaded successfully: ${bitmap.width}x${bitmap.height}")
            
            ByteArrayOutputStream().use { outputStream ->
                // BitmapをJPG形式に圧縮してoutputStreamに書き込み
                // Compress Bitmap to JPG format and write to outputStream
                // 将Bitmap压缩为JPG格式并写入outputStream
                bitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
                val bytes = outputStream.toByteArray()

                val md5 = MD5Utils.calculateMD5(bytes)
                Log.d("iLensDemo", String.format("doSendPic bytes size: %d MD5 %s", bytes.size, md5))
                val byteList = splitByteArrayIntoChunks(bytes, mtu-12)
                Log.d("iLensDemo", "Split into ${byteList.size} chunks")
                sendPICInfo(byteList, bytes.size, md5)
            }
        }
    }

    // OOMを避けるため適切なサンプリングサイズを計算
    // Calculate appropriate sampling size to avoid OOM
    // 计算适当的采样大小以避免OOM
    private fun calculateSampleSize(options: android.graphics.BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
        val height = options.outHeight
        val width = options.outWidth
        var inSampleSize = 1
        
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            
            while ((halfHeight / inSampleSize) >= reqHeight && (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        
        return inSampleSize
    }

    private fun sendPICInfo(byteList: List<ByteArray>, size: Int, md5: String) {
        Log.d("iLensDemo", "sendPICInfo called - size: $size, chunks: ${byteList.size}, mac: $mMac")
        
        if (TextUtils.isEmpty(mMac)) {
            Log.e("iLensDemo", "MAC address is empty, cannot send")
            setSendPicStatus(SendPicStatus.SEND_FAILED)
            return
        }

        val byteBuffer = ByteBuffer.allocate(37)
        byteBuffer.put(0x21.toByte())
        byteBuffer.put(HexUtil.intToLittleEndian(size))
        byteBuffer.put(ByteBuffer.wrap(md5.toByteArray()).order(ByteOrder.LITTLE_ENDIAN).array())

        Log.d("iLensDemo", "Sending PIC info to device...")
        ClientManager.getClient().write(mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_FILE_CHARACTERISTIC, byteBuffer.array()
        ) {
            Log.d("iLensDemo", "PIC info write result: $it")
            if (it == Constants.REQUEST_SUCCESS){
                Log.d("iLensDemo", "PIC info sent successfully, starting bundle transfer")
                ThreadUtils.getCachedPool().execute {
                    sendPicBundle(byteList)
                }
            }else{
                Log.e("iLensDemo", "Failed to send PIC info, result code: $it")
                setSendPicStatus(SendPicStatus.SEND_FAILED)
            }
        }
    }

    private fun  sendPicBundle(byteList: List<ByteArray>){
        Log.d("iLensDemo", "sendPicBundle started - total chunks: ${byteList.size}")
        bundleStart = true

        val total = byteList.size-1
        Thread.sleep(20)
        for ((index, bytes) in byteList.withIndex()){
            Log.d("iLensDemo", "Sending chunk $index/$total (size: ${bytes.size})")
            
            if (!bundleStart){
                Log.w("iLensDemo", "Bundle transfer cancelled at chunk $index")
                break
            }
            val  dataBody = ByteBuffer.allocate(bytes.size+7)
            dataBody.put(0x22)
            dataBody.put(HexUtil.shortToLittleEndian(total.toShort()))
            dataBody.put(HexUtil.shortToLittleEndian(index.toShort()))
            dataBody.put(HexUtil.shortToLittleEndian(bytes.size.toShort()))
            dataBody.put(bytes)
            val crc16 = CRC16.get(dataBody.array())
            val data = ByteBuffer.allocate(bytes.size+9)
            data.put(dataBody.array())
            data.put(HexUtil.toLittleEndian(crc16))
            ClientManager.getClient().writeNoRsp(mMac,
                GlobalConfig.ILENS_SERVICE,
                GlobalConfig.ILENS_FILE_CHARACTERISTIC,data.array()){
                if (it != Constants.REQUEST_SUCCESS){
                    Log.e("iLensDemo", "Failed to send chunk $index, result: $it")
                    bundleStart = false
                } else {
                    Log.v("iLensDemo", "Chunk $index sent successfully")
                }
            }

            if (index == total){
                Log.d("iLensDemo", "All chunks sent successfully!")
            }
            Thread.sleep(10)
        }
        Log.d("iLensDemo", "sendPicBundle completed")
        setSendPicStatus(SendPicStatus.SEND_FINISH)
    }

    fun splitByteArrayIntoChunks(data: ByteArray, chunkSize: Int): List<ByteArray> {
        val chunks = mutableListOf<ByteArray>()
        var index = 0

        while (index < data.size) {
            val nextChunkSize = minOf(chunkSize, data.size - index)
            val chunk = ByteArray(nextChunkSize)
            System.arraycopy(data, index, chunk, 0, nextChunkSize)
            chunks.add(chunk)
            index += nextChunkSize
        }

        return chunks
    }

    fun sendClearCmd() {
        Log.d("iLensDemo", "sendClearCmd called")
        val byteBuffer = ByteBuffer.allocate(1)
        byteBuffer.put(0x23.toByte())

        ClientManager.getClient().writeNoRsp(mMac,
            GlobalConfig.ILENS_SERVICE,
            GlobalConfig.ILENS_FILE_CHARACTERISTIC,byteBuffer.array()){
            if (it != Constants.REQUEST_SUCCESS){
                Log.e("iLensDemo", "Failed to send clear command, result: $it")
            } else {
                Log.d("iLensDemo", "Clear command sent successfully")
            }
        }
    }

    fun getAllPics(ct: Context, getPart: Boolean) {
        CoroutineScope(Dispatchers.IO).launch {
            val medias = arrayListOf<Media>()

            // ========== プリセット画像を追加 ==========
            // Add preset images from internal storage
            // 添加内部存储中的预设图片
            try {
                val presetFiles = com.okra.lisbondemo.utils.PresetImageHelper.getPresetImageFiles(ct)
                for (file in presetFiles) {
                    val media = Media(file.toURI().toString(), file.name)
                    media.size = file.length()
                    Log.d("iLensDemo", "getAllPics: preset image: ${file.name} uri=${file.toURI()}")
                    medias.add(media)
                }
                Log.d("iLensDemo", "getAllPics: added ${presetFiles.size} preset images")
            } catch (e: Exception) {
                Log.e("iLensDemo", "getAllPics: failed to load preset images: ${e.message}")
            }

            // ========== MediaStoreから画像を取得 ==========
            // Get images from MediaStore
            // 从MediaStore获取图片
            val mImageUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI

            val projImage = arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.SIZE
            )

            try {
                val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

                val mCursor = ct.contentResolver.query(
                    mImageUri,
                    projImage,
                    null,
                    null,
                    sortOrder
                )

                mCursor?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
                        val contentUri = ContentUris.withAppendedId(mImageUri, id)

                        val displayName = cursor.getString(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME))
                        val size = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE))

                        Log.e("iLensDemo", "getAllPics: displayName=$displayName  contentUri=${contentUri.toString()}")
                        val media = Media(contentUri.toString(), displayName)
                        medias.add(media)

                        if (getPart && medias.size == 5) {
                            withContext(Dispatchers.Main) {
                                updateMediaData(medias)
                            }
                            return@launch
                        }
                    }
                    withContext(Dispatchers.Main) {
                        updateMediaData(medias)
                    }
                }
            } catch (e: Exception) {
                Log.e("iLensDemo", "getAllPics failed: ${e.message}")
            }

            // MediaStoreのカーソルがnullまたは空の場合でもプリセット画像を表示
            // Show preset images even if MediaStore cursor is null or empty
            // 即使MediaStore游标为null或为空也显示预设图片
            if (medias.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    updateMediaData(medias)
                }
            }
        }
    }
}