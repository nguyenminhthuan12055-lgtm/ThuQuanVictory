import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { api, download } from "../api.js";
import { money } from "../utils.js";

// Báo cáo in A4 ngang, Times New Roman, đúng các cột như file Excel mẫu.
const CSS = `
  @page { size: A4 landscape; margin: 10mm 8mm; }
  .rp-wrap{font-family:"Times New Roman",Times,serif;font-size:10.5pt;color:#000;-webkit-print-color-adjust:exact;print-color-adjust:exact}
  .rp-wrap *{box-sizing:border-box}
  .rp-tools{padding:10px 14px;display:flex;gap:8px;background:#eef2f6;font-family:"Segoe UI",Arial,sans-serif}
  .rp-tools a,.rp-tools button{border:1px solid #bbb;background:#fff;padding:7px 14px;border-radius:5px;font-size:14px;cursor:pointer;color:#222;text-decoration:none}
  .rp-tools .p{background:#0a9d58;border-color:#0a9d58;color:#fff}
  .rp-page{padding:6mm 8mm}
  .rp-hdr{display:flex;justify-content:space-between;text-align:center;font-weight:bold}
  .rp-hdr>div{min-width:95mm}
  .rp-wrap h2{text-align:center;font-size:13pt;margin:6mm 0 4mm}
  .rp-wrap table{width:100%;border-collapse:collapse}
  .rp-wrap th,.rp-wrap td{border:1px solid #000;padding:1mm 1.2mm;font-size:10pt}
  .rp-wrap thead{display:table-header-group}
  .rp-wrap tr{page-break-inside:avoid}
  .rp-wrap th{text-align:center;font-weight:bold}
  .rp-wrap td.c{text-align:center}.rp-wrap td.r{text-align:right}
  .rp-wrap td.y{background:#ffff00}
  .rp-wrap tr.tot td{font-weight:bold}
  .rp-sign{display:flex;justify-content:space-between;margin-top:4mm;page-break-inside:avoid}
  .rp-sign>div{text-align:center;width:90mm;font-weight:bold}
  .rp-sign .sp{height:24mm}
  @media print{.rp-tools{display:none}.rp-page{padding:0}}
`;

export default function ReportPrint() {
  const [sp] = useSearchParams();
  const month = sp.get("month"),
    year = sp.get("year"),
    supplierId = sp.get("supplierId");
  const [rep, setRep] = useState(null);
  const [err, setErr] = useState("");

  const qs =
    `month=${month}&year=${year}` +
    (supplierId ? `&supplierId=${supplierId}` : "");
  useEffect(() => {
    api("/reports?" + qs)
      .then(setRep)
      .catch((e) => setErr(e.message)); /* eslint-disable-next-line */
  }, [qs]);

  if (err) return <p style={{ padding: 20 }}>{err}</p>;
  if (!rep) return <p style={{ padding: 20 }}>Đang tải báo cáo...</p>;

  const h = rep.header || {};
  const t = rep.totals;
  const [y, m, d] = rep.lastDay.split("-");

  return (
    <div className="rp-wrap">
      <style>{CSS}</style>
      <div className="rp-tools">
        <button className="p" onClick={() => window.print()}>
          In báo cáo
        </button>
        <button
          onClick={() =>
            download(
              "/reports/export?" + qs,
              `BAO_CAO_THU_QUAN_THANG_${String(month).padStart(2, "0")}_${year}.xlsx`,
            )
          }
        >
          Xuất Excel
        </button>
        <Link to="/reports">Quay lại</Link>
      </div>
      <div className="rp-page">
        <div className="rp-hdr">
          <div>
            <div>{h["org.parent"]}</div>
            <div>{h["org.name"]}</div>
          </div>
          <div>
            <div>CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM</div>
            <div>Độc lập - Tự do - Hạnh phúc</div>
          </div>
        </div>
        <h2>{rep.title}</h2>
        <table>
          <thead>
            <tr>
              <th rowSpan="2" style={{ width: "7mm" }}>
                STT
              </th>
              <th rowSpan="2">TÊN SÁCH</th>
              <th rowSpan="2">
                Đơn giá
                <br />
                nhập
              </th>
              <th rowSpan="2">
                Đơn giá
                <br />
                bán
              </th>
              <th rowSpan="2">ĐVT</th>
              <th colSpan="2">
                TỒN ĐẦU KỲ
                <br />
                (giá nhập)
              </th>
              <th colSpan="2">
                Nhập trong kỳ
                <br />
                (giá nhập)
              </th>
              <th colSpan="2">
                BÁN TRONG KỲ
                <br />
                (giá bán)
              </th>
              <th colSpan="2">
                BÁN TRONG KỲ
                <br />
                (giá nhập)
              </th>
              <th colSpan="2">
                TỒN CUỐI KỲ
                <br />
                (giá nhập)
              </th>
              <th rowSpan="2">LỢI NHUẬN</th>
            </tr>
            <tr>
              {[0, 1, 2, 3, 4].map((i) => (
                <>
                  <th key={"a" + i}>Số lượng</th>
                  <th key={"b" + i}>Giá trị</th>
                </>
              ))}
            </tr>
          </thead>
          <tbody>
            {rep.rows.map((r) => (
              <tr key={r.code}>
                <td className="c">{r.stt}</td>
                <td>{r.name}</td>
                <td className="c">{money(r.importPrice)}</td>
                <td className="r">{money(r.salePrice)}</td>
                <td className="c">{r.unit}</td>
                <td className="c">{r.openQty}</td>
                <td className="r">{money(r.openValue)}</td>
                <td className="c">{r.impQty === 0 ? "" : r.impQty}</td>
                <td className="r">{money(r.impValue)}</td>
                <td className="c">{r.soldQty}</td>
                <td className="r y">{money(r.saleValue)}</td>
                <td className="c">{r.soldQty}</td>
                <td className="r">{money(r.costValue)}</td>
                <td className="c">{r.closeQty}</td>
                <td className="r">{money(r.closeValue)}</td>
                <td className="r">{money(r.profit)}</td>
              </tr>
            ))}
            {rep.rows.length === 0 && (
              <tr>
                <td colSpan="16" className="c">
                  Không có dữ liệu trong kỳ này
                </td>
              </tr>
            )}
            <tr className="tot">
              <td colSpan="5" className="c">
                TỔNG CỘNG
              </td>
              <td className="c">{money(t.openQty)}</td>
              <td className="r">{money(t.openValue)}</td>
              <td className="c">{money(t.impQty)}</td>
              <td className="r">{money(t.impValue)}</td>
              <td className="c">{money(t.soldQty)}</td>
              <td className="r">{money(t.saleValue)}</td>
              <td className="c">{money(t.soldQty)}</td>
              <td className="r">{money(t.costValue)}</td>
              <td className="c">{money(t.closeQty)}</td>
              <td className="r">{money(t.closeValue)}</td>
              <td className="r">{money(t.profit)}</td>
            </tr>
          </tbody>
        </table>
        <div
          style={{
            textAlign: "right",
            margin: "4mm 14mm 0 0",
            fontStyle: "italic",
          }}
        >
          {h["report.place"]}, ngày {d} tháng {m} năm {y}
        </div>
        <div className="rp-sign">
          <div>
            LẬP BẢNG
            <div className="sp" />
            <span>{h["report.preparer"]}</span>
          </div>
          <div>
            GIÁM ĐỐC
            <div className="sp" />
            <span>{h["report.director"]}</span>
          </div>
        </div>
      </div>
    </div>
  );
}
