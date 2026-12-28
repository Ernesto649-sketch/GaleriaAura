package com.aura.galeria.ui;

import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.aura.galeria.R;
import com.aura.galeria.data.ImageLoader;
import com.aura.galeria.data.MediaRepository;
import com.aura.galeria.model.MediaItem;
import com.aura.galeria.view.ZoomableImageView;

import java.util.List;

public class ViewerPagerAdapter extends RecyclerView.Adapter<ViewerPagerAdapter.PageHolder> {

    public interface Callback {
        void onToggleChrome();
    }

    private final List<MediaItem> items;
    private final Callback callback;
    private boolean chromeVisible = true;

    public ViewerPagerAdapter(List<MediaItem> items, Callback callback) {
        this.items = items;
        this.callback = callback;
    }

    public void setChromeVisible(boolean visible) {
        this.chromeVisible = visible;
    }

    @NonNull
    @Override
    public PageHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_viewer_page, parent, false);
        return new PageHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull PageHolder holder, int position) {
        MediaItem item = items.get(position);
        holder.stopVideo();

        if (item.isVideo) {
            holder.pageImage.setVisibility(View.GONE);
            holder.videoContainer.setVisibility(View.VISIBLE);
            holder.pageLoading.setVisibility(View.VISIBLE);
            holder.videoControlsBar.setVisibility(chromeVisible ? View.VISIBLE : View.GONE);
            holder.btnPlayPause.setVisibility(View.VISIBLE);
            holder.btnPlayPause.setImageResource(R.drawable.ic_play);
            holder.videoCurrentTime.setText("0:00");
            holder.videoTotalTime.setText(MediaRepository.formatDuration(item.durationMs));
            holder.videoSeekBar.setProgress(0);

            holder.videoView.setVideoURI(item.uri);
            holder.videoView.setOnPreparedListener(mp -> {
                holder.pageLoading.setVisibility(View.GONE);
                mp.setLooping(false);
                int duration = mp.getDuration();
                holder.videoSeekBar.setMax(Math.max(1, duration));
                holder.videoTotalTime.setText(MediaRepository.formatDuration(duration));
                holder.videoView.seekTo(100);
            });

            holder.videoView.setOnCompletionListener(mp -> {
                holder.btnPlayPause.setImageResource(R.drawable.ic_play);
                holder.btnPlayPause.setVisibility(View.VISIBLE);
                holder.videoSeekBar.setProgress(0);
                holder.videoCurrentTime.setText("0:00");
                holder.stopProgressUpdates();
            });

            holder.videoView.setOnErrorListener((mp, what, extra) -> {
                holder.pageLoading.setVisibility(View.GONE);
                return false;
            });

            holder.btnPlayPause.setOnClickListener(v -> {
                if (holder.videoView.isPlaying()) {
                    holder.videoView.pause();
                    holder.btnPlayPause.setImageResource(R.drawable.ic_play);
                    holder.stopProgressUpdates();
                } else {
                    holder.videoView.start();
                    holder.btnPlayPause.setImageResource(R.drawable.ic_pause);
                    holder.startProgressUpdates();
                    if (!chromeVisible) {
                        holder.btnPlayPause.setVisibility(View.GONE);
                    }
                }
            });

            holder.videoContainer.setOnClickListener(v -> {
                callback.onToggleChrome();
                holder.videoControlsBar.setVisibility(holder.videoControlsBar.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
                holder.btnPlayPause.setVisibility(holder.videoView.isPlaying()
                        ? (holder.videoControlsBar.getVisibility() == View.VISIBLE ? View.VISIBLE : View.GONE)
                        : View.VISIBLE);
            });

            holder.videoSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (fromUser) {
                        holder.videoView.seekTo(progress);
                        holder.videoCurrentTime.setText(MediaRepository.formatDuration(progress));
                    }
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });
        } else {
            holder.videoContainer.setVisibility(View.GONE);
            holder.pageImage.setVisibility(View.VISIBLE);
            holder.pageLoading.setVisibility(View.VISIBLE);
            holder.pageImage.setImageDrawable(null);
            holder.pageImage.setTag(item.getUriString());
            holder.pageImage.setOnSingleTapListener(v -> callback.onToggleChrome());

            DisplayMetrics dm = holder.itemView.getContext().getResources().getDisplayMetrics();
            int maxDim = Math.min(2048, Math.max(dm.widthPixels, dm.heightPixels));
            String expected = item.getUriString();

            ImageLoader.get().loadFullImage(holder.itemView.getContext(), item.uri, maxDim, bmp -> {
                if (expected.equals(holder.pageImage.getTag())) {
                    holder.pageLoading.setVisibility(View.GONE);
                    if (bmp != null) {
                        holder.pageImage.setImageBitmap(bmp);
                    }
                }
            });
        }
    }

    @Override
    public void onViewRecycled(@NonNull PageHolder holder) {
        super.onViewRecycled(holder);
        holder.stopVideo();
        holder.pageImage.resetZoom();
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class PageHolder extends RecyclerView.ViewHolder {
        final ZoomableImageView pageImage;
        final View videoContainer;
        final VideoView videoView;
        final ImageButton btnPlayPause;
        final View videoControlsBar;
        final TextView videoCurrentTime;
        final TextView videoTotalTime;
        final SeekBar videoSeekBar;
        final ProgressBar pageLoading;

        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Runnable progressRunnable = new Runnable() {
            @Override
            public void run() {
                if (videoView.isPlaying()) {
                    int pos = videoView.getCurrentPosition();
                    videoSeekBar.setProgress(pos);
                    videoCurrentTime.setText(MediaRepository.formatDuration(pos));
                    handler.postDelayed(this, 250);
                }
            }
        };

        PageHolder(@NonNull View itemView) {
            super(itemView);
            pageImage = itemView.findViewById(R.id.pageImage);
            videoContainer = itemView.findViewById(R.id.videoContainer);
            videoView = itemView.findViewById(R.id.pageVideo);
            btnPlayPause = itemView.findViewById(R.id.btnPlayPauseCenter);
            videoControlsBar = itemView.findViewById(R.id.videoControlsBar);
            videoCurrentTime = itemView.findViewById(R.id.videoCurrentTime);
            videoTotalTime = itemView.findViewById(R.id.videoTotalTime);
            videoSeekBar = itemView.findViewById(R.id.videoSeekBar);
            pageLoading = itemView.findViewById(R.id.pageLoading);
        }

        void startProgressUpdates() {
            handler.removeCallbacks(progressRunnable);
            handler.post(progressRunnable);
        }

        void stopProgressUpdates() {
            handler.removeCallbacks(progressRunnable);
        }

        void stopVideo() {
            stopProgressUpdates();
            try {
                videoView.stopPlayback();
            } catch (Exception ignored) {
            }
        }
    }
}
