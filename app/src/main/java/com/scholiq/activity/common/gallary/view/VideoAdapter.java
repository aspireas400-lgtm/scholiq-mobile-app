package com.scholiq.activity.common.gallary.view;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.YouTubePlayerListener;
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView;
import com.scholiq.R;
import com.scholiq.dto.Gallery;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class VideoAdapter extends RecyclerView.Adapter<VideoAdapter.VideoViewHolder> {

    private Context context;
    private List<Gallery> galleryList;

    public VideoAdapter(Context context, List<Gallery> galleryList) {
        this.context = context;
        this.galleryList = galleryList;
    }

    @NonNull
    @Override
    public VideoViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        // Inflate the layout for each item in the RecyclerView
        View view = LayoutInflater.from(context).inflate(R.layout.item_video, parent, false);
        return new VideoViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VideoViewHolder holder, int position) {
        Gallery gallery = galleryList.get(position);

        // Set the video title from the Gallery object
        holder.videoTitle.setText(gallery.getTitle());

        // Extract the video ID from the URL
        String videoId = getYouTubeVideoId(gallery.getVideoURL());
        if (videoId == null) {
            holder.videoTitle.setText("Invalid YouTube URL");
            return;
        }

        // Initialize YouTube player for each item
        holder.youtubePlayerView.addYouTubePlayerListener(new YouTubePlayerListener() {
            @Override
            public void onReady(@NonNull YouTubePlayer youTubePlayer) {
                // Use the extracted video ID
                youTubePlayer.cueVideo(videoId, 0); // Start playback at 0 seconds
            }

            @Override
            public void onError(@NonNull YouTubePlayer youTubePlayer, @NonNull PlayerConstants.PlayerError playerError) {
                // Handle player errors
                holder.videoTitle.setText("Error loading video");
            }

            // Other overridden methods can remain empty unless needed
            @Override
            public void onStateChange(@NonNull YouTubePlayer youTubePlayer, @NonNull PlayerConstants.PlayerState playerState) {}
            @Override
            public void onVideoDuration(@NonNull YouTubePlayer youTubePlayer, float v) {}
            @Override
            public void onVideoLoadedFraction(@NonNull YouTubePlayer youTubePlayer, float v) {}
            @Override
            public void onPlaybackRateChange(@NonNull YouTubePlayer youTubePlayer, @NonNull PlayerConstants.PlaybackRate playbackRate) {}
            @Override
            public void onPlaybackQualityChange(@NonNull YouTubePlayer youTubePlayer, @NonNull PlayerConstants.PlaybackQuality playbackQuality) {}
            @Override
            public void onApiChange(@NonNull YouTubePlayer youTubePlayer) {}
            @Override
            public void onVideoId(@NonNull YouTubePlayer youTubePlayer, @NonNull String s) {}
            @Override
            public void onCurrentSecond(@NonNull YouTubePlayer youTubePlayer, float v) {}
        });
    }


    @Override
    public int getItemCount() {
        return galleryList.size(); // Return the number of items in the gallery list
    }

    public static class VideoViewHolder extends RecyclerView.ViewHolder {
        YouTubePlayerView youtubePlayerView;
        TextView videoTitle;

        public VideoViewHolder(@NonNull View itemView) {
            super(itemView);
            youtubePlayerView = itemView.findViewById(R.id.youtubePlayerView); // Initialize YouTubePlayerView
            videoTitle = itemView.findViewById(R.id.videoTitle); // Initialize video title TextView
        }
    }

    public static String getYouTubeVideoId(String youtubeUrl) {
        if (youtubeUrl == null || youtubeUrl.trim().isEmpty()) {
            return null;
        }
        String videoId = null;
        String pattern = "^(?:https?://)?(?:www\\.|m\\.)?(?:youtube\\.com/watch\\?v=|youtu\\.be/)([a-zA-Z0-9_-]{11}).*$";
        Pattern compiledPattern = Pattern.compile(pattern);
        Matcher matcher = compiledPattern.matcher(youtubeUrl);
        if (matcher.matches()) {
            videoId = matcher.group(1); // Extract the video ID
        }
        return videoId;
    }
}
