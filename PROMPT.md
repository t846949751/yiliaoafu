在 ~/workspace/yiliaoafu-apk/project/ 下写一个纯 Java 安卓 App「医疗阿福」，包名 com.theo.yiliaoafu，minSdk 26 targetSdk 34，单 Activity 多页面切换（底部导航或顶部标签），界面纯代码手写不用 Compose不用第三方库，只用 android.jar 自带 API。参考 ~/workspace/yianshifa-apk/project/ 的工程结构和 ~/workspace/yianshifa-apk/build_yianshifa.py 的构建方式，写一个 build_yiliaoafu.py 构建脚本（aapt2+javac+d8+zipalign+apksigner，复用 ~/workspace/android-build 工具链和 debug.keystore），最后实际构建出 ~/workspace/yiliaoafu-apk/医疗阿福.apk 并验证。

功能（个人自用，数据全存本地 SharedPreferences/文件，不联网 except AI 接口）：
1. 家庭健康档案：成员列表（姓名/关系/出生年/血型/过敏史/慢病/长期用药/备注），可新增编辑删除，切换当前成员。首次启动预置一个「我」。
2. 图片解读：从相册选图或拍照（Intent 调系统相机/相册），选类型（检查报告/病历/处方/药盒），调 Gemini API 解读（模型 gemini-4-hydrogen 不行就 gemini-3.5-flash，接口 https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent，图片 base64 inlineData，请求头 x-goog-api-key）。API Key 首次使用时弹窗让用户填并存本地，不要硬编码任何 Key。解读结果存入当前成员档案记录，可回看删除。结果页带免责声明「AI 解读仅供参考，不替代医生诊断」。
3. 健康咨询：聊天界面，提问调 Gemini 文本接口，带当前成员档案摘要作上下文，危险症状提示就医/120，回答带免责声明。
4. 健康数据：血压/血糖/体重/心率记录（数值+时间+备注），列表加简单趋势（文字或自绘折线），按成员分开。
5. 提醒：吃药/复查/体检提醒列表（标题/日期时间/备注），可新增删除，到点用 AlarmManager+Notification 通知（权限不够就降级只存列表并提示）。
6. 就医服务：挂号入口按钮跳浏览器打开医院挂号平台（如 https://www.guahao.com/ 和广西本地 https://www.gx12320.com/），云陪诊清单（就诊前准备事项勾选清单，可新增勾选删除）。

要求：中文界面，字体大一点适合看，颜色清爽医疗绿/蓝。所有网络请求放子线程，失败给中文提示。写完构建成功再结束，构建失败自己修到成功。
