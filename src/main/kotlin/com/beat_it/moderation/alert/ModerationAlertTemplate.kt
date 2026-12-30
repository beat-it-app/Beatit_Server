package com.beat_it.moderation.alert

object ModerationAlertTemplate {

    private const val LOGO_URL =
        "https://d35igkpa6kzkgw.cloudfront.net/common/778a0dbb-f8a2-4835-82fb-474f5dfefde3_beatit_img.png"

    /**
     * @param heading 제목 첫 줄 (흰색), 예: "새로운 신고가"
     * @param highlight 제목 강조 단어 (주황색), 예: "접수"
     * @param headingSuffix 제목 끝말 (흰색), 예: "되었습니다."
     * @param intro 본문 안내 문장
     * @param rows 정보 표 (항목 이름 to 값)
     * @param contentLabel 강조 박스 제목 (null이면 박스 없음)
     * @param content 강조 박스 내용 (신고된 콘텐츠 등)
     * @param notice 회색 안내 문구
     */
    fun render(
        heading: String,
        highlight: String,
        headingSuffix: String,
        intro: String,
        rows: List<Pair<String, String>>,
        contentLabel: String? = null,
        content: String? = null,
        notice: String
    ): String {
        val rowsHtml = rows.joinToString("") { (label, value) ->
            """
            <tr>
                <td style="padding: 10px 0; width: 120px; font-size: 15px; color: #8d8d8d; vertical-align: top;">${escape(label)}</td>
                <td style="padding: 10px 0; font-size: 15px; color: #303030; font-weight: 600; word-break: break-all;">${escape(value)}</td>
            </tr>
            """
        }

        val contentHtml = if (contentLabel != null) {
            """
            <tr>
                <td style="padding: 24px 20px 0 20px">
                    <p style="margin: 0 0 12px; font-size: 16px; font-weight: 600;">${escape(contentLabel)}</p>
                    <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="border-top: 2px solid #303030; border-bottom: 2px solid #303030;">
                        <tr>
                            <td style="padding: 24px 8px; font-size: 16px; line-height: 150%; color: #303030; word-break: break-all;">
                                ${escape(content ?: "-").replace("\n", "<br />")}
                            </td>
                        </tr>
                    </table>
                </td>
            </tr>
            """
        } else {
            ""
        }

        return """
            <!doctype html>
            <html lang="ko">
            <head>
                <meta charset="UTF-8" />
                <meta name="viewport" content="width=device-width, initial-scale=1.0" />
                <meta name="color-scheme" content="light dark" />
                <title>Beat It 운영자 알림</title>
                <style>
                    :root { color-scheme: light dark; supported-color-schemes: light dark; }
                    @media (prefers-color-scheme: dark) {
                        .keep-black-bg { background-color: #000000 !important; }
                        .keep-white-text { color: #ffffff !important; }
                        .keep-orange-text { color: #ff5518 !important; }
                    }
                    [data-ogsb] .keep-black-bg { background-color: #000000 !important; }
                    [data-ogsc] .keep-white-text { color: #ffffff !important; }
                    [data-ogsc] .keep-orange-text { color: #ff5518 !important; }
                    u + .body .gmail-blend-screen { background: #000000; mix-blend-mode: screen; }
                    u + .body .gmail-blend-difference { background: #000000; mix-blend-mode: difference; }
                </style>
            </head>
            <body class="body" style="margin: 0; padding: 0">
                <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="border-collapse: collapse">
                    <tr>
                        <td align="center" style="padding: 32px 16px">
                            <table role="presentation" width="100%" cellpadding="0" cellspacing="0" border="0" style="max-width: 600px; background-color: #ffffff">
                                <tr>
                                    <td class="keep-black-bg" bgcolor="#000000" style="padding: 40px 32px 24px; background-color: #000000; background-image: linear-gradient(#000000, #000000); color: #ffffff;">
                                        <img src="$LOGO_URL" alt="Beat It" height="20" style="display: block; height: 20px; width: auto; border: 0; padding: 0 0 20px 0;" />
                                        <div class="gmail-blend-screen"><div class="gmail-blend-difference">
                                            <div class="keep-white-text" style="margin: 0; font-size: 28px; color: #ffffff;">${escape(heading)}</div>
                                        </div></div>
                                        <span class="keep-orange-text" style="margin: 0; font-size: 28px; color: #ff5518;">${escape(highlight)}</span>
                                        <span class="gmail-blend-screen" style="display: inline-block;"><span class="gmail-blend-difference" style="display: inline-block;"><span class="keep-white-text" style="display: inline-block; margin: 0; font-size: 28px; color: #ffffff;">${escape(headingSuffix)}</span></span></span>
                                    </td>
                                </tr>
                                <tr>
                                    <td style="padding: 24px 20px 8px 20px">
                                        <p style="font-size: 16px; font-weight: 400; color: #676767;">Beat It 운영자 알림</p>
                                        <p style="font-size: 18px; line-height: 144.444%;">${escape(intro)}</p>
                                    </td>
                                </tr>
                                <tr>
                                    <td style="padding: 0 20px">
                                        <table role="presentation" width="100%" cellpadding="0" cellspacing="0" style="border-top: 1px solid #e5e5e5;">
                                            $rowsHtml
                                        </table>
                                    </td>
                                </tr>
                                $contentHtml
                                <tr>
                                    <td style="padding: 16px 20px 0 20px">
                                        <p style="font-size: 16px; color: #8d8d8d;">${escape(notice)}</p>
                                    </td>
                                </tr>
                                <tr>
                                    <td style="padding: 24px 20px 30px 20px">
                                        <p style="font-size: 14px; color: #afafaf;">본 메일은 시스템에 의해 자동 발송되었습니다. 회신하지 마십시오.</p>
                                    </td>
                                </tr>
                            </table>
                        </td>
                    </tr>
                </table>
            </body>
            </html>
        """.trimIndent()
    }

    private fun escape(text: String): String =
        text.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")
}
