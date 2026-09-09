from pathlib import Path
import subprocess,imageio_ffmpeg,json
w=Path(__file__).parent;f=imageio_ffmpeg.get_ffmpeg_exe()
# End before source fade-out at frame 819; wrap a 24-frame crossfade.
# The last frame resolves to original frame 23, then loops to frame 24.
filters="[0:v]split=3[a][b][c];[a]trim=start_frame=24:end_frame=795,setpts=PTS-STARTPTS[body];[b]trim=start_frame=795:end_frame=819,setpts=PTS-STARTPTS[tail];[c]trim=start_frame=0:end_frame=24,setpts=PTS-STARTPTS[head];[tail][head]blend=all_expr='A*(1-min(1,max(0,(N-1)/23)))+B*min(1,max(0,(N-1)/23))':shortest=1[wrap];[body][wrap]concat=n=2:v=1:a=0,format=yuv420p[out]"
args=[f,'-v','warning','-y','-i','/private/tmp/wallpaper-video-10017/set32_video.mp4','-filter_complex',filters,'-map','[out]','-r','30','-video_track_timescale','15360','-an','-c:v','libx265','-preset','fast','-crf','18','-x265-params','pools=4:frame-threads=2:keyint=30:min-keyint=30:scenecut=0','-pix_fmt','yuv420p','-tag:v','hvc1','-movflags','+faststart',str(w/'set32_video.mp4')]
with (w/'encode.log').open('w') as log:subprocess.run(args,stderr=log,check=True)
(w/'loop-method.json').write_text(json.dumps({'source_end_frame_exclusive':819,'removed_source_fade_start_seconds':27.3,'crossfade_frames':24,'first_source_frame':24,'last_resolves_to_source_frame':23,'expected_frames':795,'fps':30,'expected_duration':26.5},indent=2));print('Loop transition encoded',flush=True)
