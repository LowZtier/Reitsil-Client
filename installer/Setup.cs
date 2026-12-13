using System;
using System.IO;
using System.IO.Compression;
using System.Drawing;
using System.Reflection;
using System.Net;
using System.Threading.Tasks;
using System.Collections.Generic;
using System.Security.Cryptography;
using System.Windows.Forms;

static partial class Setup {
    const string Json = "versions/Reitsil/Reitsil.json";
    const string Opti = "libraries/optifine/OptiFine/1.7.10_HD_U_E7/OptiFine-1.7.10_HD_U_E7.jar";
    static Stream Resource(string name) { return Assembly.GetExecutingAssembly().GetManifestResourceStream(name); }
    static string Hash(Stream stream, bool sha1=false) {
        using (HashAlgorithm h = sha1 ? (HashAlgorithm)SHA1.Create() : SHA256.Create())
            return BitConverter.ToString(h.ComputeHash(stream)).Replace("-","");
    }
    static string Digest(string file,bool sha1=false) {
        using(var stream=File.OpenRead(file)) return Hash(stream,sha1);
    }
    static void CheckPath(string root,string rel) {
        string part=root;
        foreach(string name in rel.Split(new char[] { '/' })) {
            if(name.Length==0||name==".."||name=="."||name.Contains(":")||name.Contains("\\"))
                throw new IOException("安装包内路径无效");
            part=Path.Combine(part,name);
            if((File.Exists(part)||Directory.Exists(part))&&(File.GetAttributes(part)&FileAttributes.ReparsePoint)!=0)
                throw new IOException("无法写入重定向目录 "+part);
        }
    }
    static string Install(string folder,bool opti,bool java,Action<string> status) {
        if(String.IsNullOrWhiteSpace(folder)) throw new IOException("请先选择 .minecraft 文件夹");
        var dir=new DirectoryInfo(folder.Trim().Trim(new char[] { '"' }));
        if(!dir.Exists || dir.Parent==null || !String.Equals(dir.Name,".minecraft",StringComparison.OrdinalIgnoreCase))
            throw new IOException("请选择 .minecraft 文件夹，不要选 versions 或游戏版本");
        string root=dir.FullName, jre=null;
        string id=DateTime.Now.ToString("yyyyMMdd-HHmmss")+"-"+Guid.NewGuid().ToString("N").Substring(0,8);
        string tmp=Path.Combine(root,".reitsil-"+id);
        string backup=Path.Combine(root,"Reitsil-backups",id);
        CheckPath(root,"Reitsil-backups/"+id);
        var files=new List<string>();
        var consumed=new List<string>();
        var changed=new List<string>();
        var previous=new List<string>();
        Directory.CreateDirectory(tmp);
        try {
            status("正在校验安装包");
            using(Stream archive=Resource("client.zip")) {
                using(Stream expected=Resource("client.sha256"))
                using(var reader=new StreamReader(expected))
                    if(Hash(archive)!=reader.ReadToEnd().Trim()) throw new IOException("安装包校验失败，请重新下载");
                archive.Position=0;
                using(var z=new ZipArchive(archive,ZipArchiveMode.Read)) {
                    foreach(var item in z.Entries) {
                        string rel=item.FullName;
                        if(rel.EndsWith("/"))continue;
                        if(rel!=Logo&&rel!=Json&&!rel.StartsWith("libraries/",StringComparison.Ordinal))throw new InvalidDataException();
                        CheckPath(root,rel);
                        string stage=Path.Combine(tmp,rel),dest=Path.Combine(root,rel);
                        Directory.CreateDirectory(Path.GetDirectoryName(stage));
                        using(var src=opti&&rel==Json?Resource("opti.json"):item.Open())
                        using(var dst=File.Create(stage)) src.CopyTo(dst);
                        if(File.Exists(dest)){
                            if(Digest(dest)==Digest(stage))continue;
                            if(rel!=Logo&&rel!=Json&&!rel.StartsWith("libraries/dev/qiyu/Reitsil/",StringComparison.Ordinal))
                                throw new IOException("共享库校验不一致，未覆盖，请先修复 "+dest);
                        }
                        files.Add(rel);
                    }
                }
            }
            IconSettings(root,tmp,files);
            if(java){
                jre=Java(root,tmp,files,status);
                CheckPath(root,"Reitsil-Java8.txt");
                File.WriteAllText(Path.Combine(tmp,"Reitsil-Java8.txt"),jre,System.Text.Encoding.UTF8);
                if(!File.Exists(Path.Combine(root,"Reitsil-Java8.txt"))||File.ReadAllText(Path.Combine(root,"Reitsil-Java8.txt"))!=jre)
                    files.Add("Reitsil-Java8.txt");
            }
            status("正在准备 Minecraft 1.7.10"+(opti?" 和 OptiFine E7":""));
            Prepare(root,tmp,files,consumed,opti,status);
            status("正在安装 Reitsil Client");
            // Publish the launcher entry last. Only files we touched participate in rollback.
            if(files.Remove(Json))files.Add(Json);
            try {
                foreach(string rel in files) {
                    string dest=Path.Combine(root,rel),copy=Path.Combine(backup,rel);
                    Directory.CreateDirectory(Path.GetDirectoryName(dest));
                    if(File.Exists(dest)){
                        Directory.CreateDirectory(Path.GetDirectoryName(copy));
                        File.Move(dest,copy);
                        previous.Add(rel);
                    }
                    File.Move(Path.Combine(tmp,rel),dest);
                    changed.Add(rel);
                }
            } catch(Exception error) {
                bool failed=false;
                changed.Reverse();
                foreach(string rel in changed)try{File.Delete(Path.Combine(root,rel));}catch{failed=true;}
                foreach(string rel in previous)try{File.Move(Path.Combine(backup,rel),Path.Combine(root,rel));}catch{failed=true;}
                if(failed)throw new IOException("自动还原未完成，请检查备份 "+backup+"\n"+error.Message);
                throw new IOException("安装未完成，文件已还原。请关闭游戏并检查写入权限\n"+error.Message);
            }
            foreach(string path in consumed) {
                try {File.Delete(path);}catch(IOException){}catch(UnauthorizedAccessException){}
            }
            return "Reitsil 3.1.2  ·  "+(opti?"OptiFine E7":"Vanilla")+"\n请刷新 PCL2 版本列表，选择 Reitsil 和 Java 8 启动"+
                (jre==null?"":"\nJava 8 路径已写入安装目录内的 Reitsil-Java8.txt\n"+jre)+
                (previous.Count==0?"":"\n旧文件已备份到 "+backup);
        } finally { try{Directory.Delete(tmp,true);}catch(IOException){}catch(UnauthorizedAccessException){} }
    }

    [STAThread] public static int Main(string[] args) {
        ServicePointManager.SecurityProtocol=SecurityProtocolType.Tls12;
        ServicePointManager.DefaultConnectionLimit=8;
        if(args.Length!=0) {
            if((args.Length!=2&&(args.Length!=3||args[2]!="--java8"))||(args[0]!="--install"&&args[0]!="--vanilla"))return 2;
            try { Console.WriteLine(Install(args[1],args[0]=="--install",args.Length==3,msg=>{}));return 0; }
            catch(Exception e){Console.Error.WriteLine(e.Message);return 1;}
        }
        Application.EnableVisualStyles();
        Application.SetCompatibleTextRenderingDefault(false);
        using(var form=new Form()) {
            form.Text="Reitsil Client  /  安装";form.ClientSize=new Size(552,292);
            form.StartPosition=FormStartPosition.CenterScreen;
            form.FormBorderStyle=FormBorderStyle.FixedDialog;form.MaximizeBox=false;
            form.BackColor=Color.FromArgb(28,25,44);form.ForeColor=Color.White;
            form.Font=new Font("Microsoft YaHei UI",10);
            form.AutoScaleMode=AutoScaleMode.Dpi;
            var title=new Label{Text="REITSIL    /    CLIENT     3.1.2",Font=new Font("Segoe UI",17,FontStyle.Bold),AutoSize=true,Left=22,Top=18,ForeColor=Color.FromArgb(208,191,255)};
            var hint=new Label{Text="选择 .minecraft 文件夹，将自动补齐 Minecraft 1.7.10 和游戏资源",Left=24,Top=75,AutoSize=true};
            var field=new TextBox{Left=26,Top=108,Width=402};
            string normal=Path.Combine(Environment.GetFolderPath(Environment.SpecialFolder.ApplicationData),".minecraft");
            if(Directory.Exists(normal))field.Text=normal;
            var browse=new Button{Text="选择文件夹",Left=436,Top=104,Size=new Size(92,34),FlatStyle=FlatStyle.Flat};
            var opt=new CheckBox{Text="安装 OptiFine E7",AutoSize=true,Checked=true,Left=26,Top=153};
            var jre=new CheckBox{Text="安装最新 Java 8（独立运行环境）",AutoSize=true,Left=212,Top=153};
            var note=new Label{Text="独立安装为 Reitsil，保留原版本和存档",AutoSize=true,Left=24,Top=228,ForeColor=Color.Lavender};
            var go=new Button{Text="安装",Left=374,Top=216,Size=new Size(154,45),FlatStyle=FlatStyle.Flat,BackColor=Color.FromArgb(202,180,255),ForeColor=form.BackColor};
            browse.Click+=delegate{
                using(var dialog=new FolderBrowserDialog{Description="选择 .minecraft 文件夹",ShowNewFolderButton=true}){
                    if(Directory.Exists(field.Text))dialog.SelectedPath=field.Text;
                    if(dialog.ShowDialog(form)==DialogResult.OK)field.Text=dialog.SelectedPath;
                }
            };
            form.FormClosing+=delegate(object sender,FormClosingEventArgs ev){if(!go.Enabled)ev.Cancel=true;};
            go.Click+=async delegate{
                string path=field.Text;
                bool opti=opt.Checked,java=jre.Checked;
                go.Enabled=browse.Enabled=field.Enabled=opt.Enabled=jre.Enabled=false;
                go.Text="安装中...";
                var progress=new Progress<string>(msg=>note.Text=msg);
                IProgress<string> reporter=progress;
                try{
                    string result=await Task.Run(()=>Install(path,opti,java,reporter.Report));
                    MessageBox.Show(form,result,"安装完成",MessageBoxButtons.OK,MessageBoxIcon.Information);
                    go.Enabled=true; form.Close();
                }catch(Exception e){MessageBox.Show(form,e.Message,"安装失败",MessageBoxButtons.OK,MessageBoxIcon.Warning);}
                finally{if(!form.IsDisposed){go.Enabled=browse.Enabled=field.Enabled=opt.Enabled=jre.Enabled=true;go.Text="安装";}}
            };
            form.Controls.AddRange(new Control[]{title,hint,field,browse,opt,jre,note,go});
            if(field.Text=="")form.Shown+=delegate{browse.PerformClick();};
            Application.Run(form);
        }
        return 0;
    }
}
