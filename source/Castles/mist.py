from pathlib import Path
import zipfile,os
p=Path(os.environ['LOCALAPPDATA'])/'TaigaBuild/output'
s=p/'shaderpacks/ComplementaryReimagined_r5.3.zip'
out=s.parent
fog=b'''
        #ifdef OVERWORLD
        // Cold valley mist: day 1 and 5 of each eight-day cycle, or a passing rain bank.
        float crownsDay = float(worldDay);
        float crownsHour = float(worldTime);
        float crownsDawn = (1.0 - step(0.5, abs(mod(crownsDay,4.0)-1.0)))
             * smoothstep(0.0,350.0,crownsHour)*(1.0-smoothstep(1550.0,3050.0,crownsHour));
        float crownsBank = rainFactor * smoothstep(0.22,0.96,sin(crownsHour*0.0015707963+0.25));
        float crownsStrength = max(crownsDawn,crownsBank) * smoothstep(0.09,0.65,eyeBrightnessM);
        float crownsDist = max(lViewPos-9.0,0.0);
        float crownsMist = (1.0-exp(-crownsDist*crownsDist*0.00034))*crownsStrength;
        fog = max(fog,0.94*crownsMist);
        #endif
'''
with zipfile.ZipFile(s) as z,zipfile.ZipFile(out/'Taiga-Mist-r5.3.zip','w',zipfile.ZIP_DEFLATED) as dst:
 for x in z.namelist():
  d=z.read(x)
  if x.endswith('fog/mainFog.glsl'):
   assert d.count(b'fog *= altitudeFactor;')==1
   d=d.replace(b'fog *= altitudeFactor;',b'fog *= altitudeFactor;'+fog)
  dst.writestr(x,d)
