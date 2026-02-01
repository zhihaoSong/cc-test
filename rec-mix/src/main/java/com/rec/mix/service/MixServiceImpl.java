package com.rec.mix.service;

import com.rec.common.model.RecItem;
import com.rec.common.model.UserContext;
import com.rec.common.service.MixService;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class MixServiceImpl implements MixService {

    private static final double TARGET_VIDEO_RATIO = 0.5;

    @Override
    public List<RecItem> mix(UserContext userContext, List<RecItem> candidates, int limit) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }

        // 分离图文和视频
        List<RecItem> notes = candidates.stream()
                .filter(i -> "note".equals(i.getItemType()))
                .collect(Collectors.toList());
        List<RecItem> videos = candidates.stream()
                .filter(i -> "video".equals(i.getItemType()))
                .collect(Collectors.toList());

        // 贪心混排
        List<RecItem> result = new ArrayList<>();
        int noteIdx = 0, videoIdx = 0;
        int noteCount = 0, videoCount = 0;

        for (int i = 0; i < limit; i++) {
            boolean shouldAddVideo = shouldInsertVideo(i, videoCount, noteCount);

            if (shouldAddVideo && videoIdx < videos.size()) {
                result.add(videos.get(videoIdx++));
                videoCount++;
            } else if (noteIdx < notes.size()) {
                result.add(notes.get(noteIdx++));
                noteCount++;
            } else if (videoIdx < videos.size()) {
                result.add(videos.get(videoIdx++));
                videoCount++;
            }
        }

        return result;
    }

    private boolean shouldInsertVideo(int position, int videoCount, int noteCount) {
        if (position == 0) {
            return false; // 首位放图文
        }
        int total = videoCount + noteCount;
        if (total == 0) {
            return false;
        }
        double currentRatio = (double) videoCount / total;
        return currentRatio < TARGET_VIDEO_RATIO;
    }
}
