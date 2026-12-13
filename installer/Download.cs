using System;
using System.IO;
using System.IO.Compression;
using System.Collections.Generic;
using System.Net;
using System.Text;
using System.Text.RegularExpressions;
using System.Threading;
using System.Threading.Tasks;

static partial class Setup {
    const string Logo="versions/Reitsil/PCL/Logo.png", Ini="versions/Reitsil/PCL/Setup.ini";
    const string E7="8BCD9D83DE001A0591F498105F369F070C47D2C9192774D5A5B69F646E44FAB4";
    class Http : WebClient {
        public Http(){ Headers[HttpRequestHeader.UserAgent]="Reitsil-Setup/3.1.2"; }
        protected override WebRequest GetWebRequest(Uri address) {
            if(address.Scheme!="https")throw new IOException("下载地址无效");
            WebRequest request=base.GetWebRequest(address);
            request.Timeout=45000;
            ((HttpWebRequest)request).ReadWriteTimeout=45000;
            return request;
        }
    }
    static string Read(string url) {
        using(var c=new Http())return c.DownloadString(url);
    }
    static bool Matches(string file,string sha) {
        return File.Exists(file)&&Digest(file,sha.Length==40).Equals(sha,StringComparison.OrdinalIgnoreCase);
    }
    static string Cache(string root,string sha,Func<string> url) {
        string rel="Reitsil-cache/"+sha.ToLowerInvariant();
        CheckPath(root,rel);
        string path=Path.Combine(root,rel);
        if(Matches(path,sha))return path;
        Directory.CreateDirectory(Path.GetDirectoryName(path));
        for(int i=0;;i++) {
            string part=path+"-"+Guid.NewGuid().ToString("N")+".tmp";
            try {
                using(var c=new Http())c.DownloadFile(url(),part);
                if(!Matches(part,sha))throw new IOException("下载内容校验失败");
                if(File.Exists(path))File.Delete(path);
                File.Move(part,path);
                return path;
            } catch(Exception ex) {
                if(i==2)throw new IOException(ex.Message,ex);
                Thread.Sleep(400*(i+1));
            } finally {if(File.Exists(part))File.Delete(part);}
        }
    }
    static string OptiUrl() {
        const string page="https://optifine.net/";
        string text=WebUtility.HtmlDecode(Read(page+"adloadx?f=OptiFine_1.7.10_HD_U_E7.jar"));
        Match link=Regex.Match(text,@"downloadx\?f=OptiFine_1\.7\.10_HD_U_E7\.jar&x=[a-zA-Z0-9_-]+");
        if(!link.Success)throw new IOException("OptiFine 官网暂未提供下载链接，可取消勾选后重试");
        return page+link.Value;
    }
    static string Java(string root,string tmp,List<string> files,Action<string> status) {
        string arch=Environment.Is64BitOperatingSystem?"x64":"x32";
        status("正在检查最新的 Temurin Java 8");
        string response=Read("https://api.adoptium.net/v3/assets/latest/8/hotspot?architecture="+arch+"&image_type=jre&os=windows&vendor=eclipse");
        string info=Regex.Match(response,"\"package\"\\s*:\\s*\\{[^{}]+\\}").Value;
        string sum=Regex.Match(info,"\"checksum\"\\s*:\\s*\"([a-fA-F0-9]{64})\"").Groups[1].Value;
        string link=Regex.Match(info,"\"link\"\\s*:\\s*\"(https://github.com/adoptium/temurin8-binaries/releases/download/[a-zA-Z0-9+%._/-]+\\.zip)\"").Groups[1].Value;
        if(sum.Length!=64||link.Length==0)throw new IOException("无法获取此系统的 Java 8，请检查网络或取消勾选");
        string prefix="runtime/reitsil-8-"+sum.Substring(0,12)+"/";
        status("正在下载并验证 Java 8");
        string archive=Cache(root,sum,()=>link);
        bool javaw=false,jvm=false;
        using(var f=File.OpenRead(archive))
        using(var zip=new ZipArchive(f,ZipArchiveMode.Read)){
            foreach(var item in zip.Entries) {
                int n=item.FullName.IndexOf('/');
                if(n<1||item.FullName.EndsWith("/"))continue;
                string name=item.FullName.Substring(n+1);
                string rel=prefix+name;
                CheckPath(root,rel);
                string stage=Path.Combine(tmp,rel),dest=Path.Combine(root,rel);
                Directory.CreateDirectory(Path.GetDirectoryName(stage));
                using(var src=item.Open())using(var dst=File.Create(stage))src.CopyTo(dst);
                if(!File.Exists(dest)||Digest(dest)!=Digest(stage))files.Add(rel);
                javaw|=name=="bin/javaw.exe";
                jvm|=name=="bin/server/jvm.dll"||name=="bin/client/jvm.dll";
            }
        }
        if(!javaw||!jvm)throw new IOException("Java 8 运行环境不完整");
        return Path.GetFullPath(Path.Combine(root,prefix+"bin/javaw.exe"));
    }
    static void Prepare(string root,string tmp,List<string> files,List<string> consumed,bool opti,Action<string> status) {
        var all=new List<string[]>();
        using(var reader=new StreamReader(Resource("downloads"))) {
            string line;
            while((line=reader.ReadLine())!=null)all.Add(line.Split(new char[]{'\t'}));
        }
        if(opti)all.Insert(0,new string[]{Opti,E7,""});
        int count=0;
        try {
            Parallel.ForEach(all,new ParallelOptions{MaxDegreeOfParallelism=6},row=>{
                string rel=row[0],dest=Path.Combine(root,rel),stage=Path.Combine(tmp,rel);
                try {
                    CheckPath(root,rel);
                    if(!Matches(dest,row[1])){
                        string verified=Cache(root,row[1],()=>rel==Opti?OptiUrl():row[2]);
                        Directory.CreateDirectory(Path.GetDirectoryName(stage));
                        File.Copy(verified,stage);
                        lock(files){files.Add(rel);consumed.Add(verified);}
                    }
                    int i=Interlocked.Increment(ref count);
                    if(i%5==0||i==all.Count)status("检查及下载游戏资源   "+i+" / "+all.Count);
                } catch(Exception e){throw new IOException("安装依赖失败   "+rel+"\n"+e.Message,e);}
            });
        }catch(AggregateException e){throw e.Flatten().InnerExceptions[0];}
        string version="versions/1.7.10/1.7.10.json";
        if(files.Remove(version))files.Add(version);
    }
    static void IconSettings(string root,string tmp,List<string> files) {
        CheckPath(root,Ini);
        string dest=Path.Combine(root,Ini),stage=Path.Combine(tmp,Ini);
        string text=File.Exists(dest)?File.ReadAllText(dest):"";
        text=Regex.Replace(text,@"(?im)^(LogoCustom|Logo):[^\r\n]*\r?\n?","");
        if(text.Length!=0&&!text.EndsWith("\n"))text+="\r\n";
        Directory.CreateDirectory(Path.GetDirectoryName(stage));
        File.WriteAllText(stage,text+"Logo:PCL\\Logo.png\r\nLogoCustom:True\r\n",new UTF8Encoding(false));
        if(!File.Exists(dest)||Digest(dest)!=Digest(stage))files.Add(Ini);
    }
}
