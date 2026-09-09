from pathlib import Path
import subprocess,time,json,hashlib,os
import numpy as np
import torch,imageio_ffmpeg
from PIL import Image,ImageFilter,ImageOps
from srvgg_arch import SRVGGNetCompact
p=Path(__file__).parent; weights=Path(os.environ.get('REALESRGAN_WEIGHTS',str(p/'realesr-general-x4v3.pth')))
assert hashlib.sha256(weights.read_bytes()).hexdigest()=='8dc7edb9ac80ccdc30c3a5dca6616509367f05fbc184ad95b731f05bece96292'
torch.set_num_threads(4); assert torch.backends.mps.is_available()
m=SRVGGNetCompact(num_conv=32);d=torch.load(weights,map_location='cpu',weights_only=True);m.load_state_dict(d.get('params_ema',d.get('params')));m=m.eval().to('mps').half()
f=imageio_ffmpeg.get_ffmpeg_exe(); dec=subprocess.Popen([f,'-v','error','-i',os.environ.get('SOURCE_VIDEO',str(p/'source.mp4')),'-an','-f','rawvideo','-pix_fmt','rgb24','pipe:1'],stdout=subprocess.PIPE)
log=open(p/'encode.log','w'); enc=subprocess.Popen([f,'-v','warning','-y','-f','rawvideo','-pix_fmt','rgb24','-s','1920x2560','-r','30','-i','pipe:0','-vf','transpose=1','-an','-c:v','libx265','-preset','fast','-crf','19','-x265-params','pools=4:frame-threads=2','-pix_fmt','yuv420p','-tag:v','hvc1','-movflags','+faststart',str(p/'set32_video.mp4')],stdin=subprocess.PIPE,stderr=log)
n=0;start=time.time()
with torch.inference_mode():
 while True:
  b=dec.stdout.read(1080*1920*3)
  if not b:break
  assert len(b)==1080*1920*3
  arr=np.frombuffer(b,np.uint8).reshape(1920,1080,3)
  # Tiles preserve native source pixels and bound GPU memory; overlap removes convolution borders.
  hi=Image.new('RGB',(4320,7680))
  for y in range(0,1920,480):
   for x in range(0,1080,540):
    x0=max(0,x-24);y0=max(0,y-24);x1=min(1080,x+540+24);y1=min(1920,y+480+24)
    t=torch.from_numpy(arr[y0:y1,x0:x1].copy()).permute(2,0,1).unsqueeze(0).to('mps',dtype=torch.float16)/255
    out=m(t).clamp_(0,1).float().cpu()[0].permute(1,2,0).numpy(); tile=Image.fromarray(np.round(out*255).astype(np.uint8))
    hi.paste(tile.crop(((x-x0)*4,(y-y0)*4,(min(x+540,1080)-x0)*4,(min(y+480,1920)-y0)*4)),(x*4,y*4));del t,out,tile
  foreground=hi.resize((1440,2560),Image.Resampling.LANCZOS)
  canvas=ImageOps.fit(Image.fromarray(arr),(1920,2560),method=Image.Resampling.LANCZOS).filter(ImageFilter.GaussianBlur(45));canvas.paste(foreground,(240,0))
  enc.stdin.write(canvas.tobytes())
  if n in (0,150,450,750):canvas.save(p/f'frame-{n:03}.jpg',quality=94)
  n+=1
  if n%30==0 or n==1: print(f'AI frames {n}, elapsed {time.time()-start:.1f}s',flush=True)
enc.stdin.close();assert enc.wait()==0;assert dec.wait()==0
(p/'processing.json').write_text(json.dumps({'frames':n,'fps':30,'source':[1080,1920],'ai_scale':4,'model':'realesr-general-x4v3','delivery':[1920,2560],'encoded':[2560,1920],'audio':False,'composition':'full source at 1440x2560 centered; 240px source-blurred side fill','seconds':time.time()-start},indent=2));print('DONE',n,flush=True)
