import { useEffect, useState } from "react";
import { api } from "../api.js";
import { money } from "../utils.js";
import { Err } from "./Alert.jsx";
import DonutChart from "./charts/DonutChart.jsx";

const METRICS = [
  ["sold_revenue", "Doanh thu bán ra"],
  ["sold_qty", "Số lượng bán ra"],
  ["import_value", "Giá trị nhập kho"],
  ["import_qty", "Số lượng nhập kho"],
  ["stock_qty", "Tồn kho hiện tại"],
];
const colorOf = (id) =>
  `var(--series-${((((Number(id) - 1) % 8) + 8) % 8) + 1})`;

export default function SupplierShare() {
  const now = new Date();
  const [metric, setMetric] = useState("sold_revenue");
  const [period, setPeriod] = useState("year");
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [data, setData] = useState(null);
  const [err, setErr] = useState("");

  const noTime = metric === "stock_qty";

  useEffect(() => {
    if (period !== "all" && (!Number(year) || Number(year) < 2000)) return;
    const qs = `metric=${metric}&period=${period}&year=${year}&month=${month}`;
    const t = setTimeout(
      () =>
        api("/dashboard/supplier-share?" + qs)
          .then((d) => {
            setData(d);
            setErr("");
          })
          .catch((e) => setErr(e.message)),
      250,
    );
    return () => clearTimeout(t);
  }, [metric, period, year, month]);

  const periodText = noTime
    ? "tại thời điểm hiện tại"
    : period === "all"
      ? "trong toàn bộ thời gian"
      : period === "year"
        ? `năm ${data?.year ?? year}`
        : `tháng ${data?.month ?? month}/${data?.year ?? year}`;

  return (
    <div className="card">
      <div className="rowline" style={{ alignItems: "flex-start" }}>
        <h2 style={{ margin: 0 }}>Thị phần cung cấp sách theo nhà cung cấp</h2>
        <div className="row" style={{ margin: 0 }}>
          <div>
            <label>Chỉ tiêu</label>
            <select value={metric} onChange={(e) => setMetric(e.target.value)}>
              {METRICS.map(([k, v]) => (
                <option key={k} value={k}>
                  {v}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label>Phạm vi</label>
            <select
              value={period}
              disabled={noTime}
              onChange={(e) => setPeriod(e.target.value)}
            >
              <option value="year">Theo năm</option>
              <option value="month">Theo tháng</option>
              <option value="all">Toàn bộ thời gian</option>
            </select>
          </div>
          <div>
            <label>Tháng</label>
            <select
              value={month}
              disabled={noTime || period !== "month"}
              onChange={(e) => setMonth(e.target.value)}
            >
              {Array.from({ length: 12 }, (_, i) => (
                <option key={i + 1} value={i + 1}>
                  {i + 1}
                </option>
              ))}
            </select>
          </div>
          <div>
            <label>Năm</label>
            <input
              type="number"
              style={{ width: 90 }}
              value={year}
              disabled={noTime || period === "all"}
              onChange={(e) => setYear(e.target.value)}
            />
          </div>
        </div>
      </div>
      <Err text={err} />
      {data && (
        <>
          <p className="muted" style={{ marginTop: 0 }}>
            {data.label} {periodText}
          </p>
          {data.total <= 0 ? (
            <p className="muted">
              Chưa có số liệu {data.label.toLowerCase()} trong phạm vi này nên
              chưa tính được thị phần.
            </p>
          ) : (
            <DonutChart
              data={data.items.map((i) => ({
                key: String(i.id),
                label: i.name,
                value: Number(i.value),
                color: colorOf(i.id),
              }))}
              label={`Thị phần theo nhà cung cấp: ${data.label}`}
              unit={data.unit}
              totalLabel="Tổng"
              formatValue={money}
              size={236}
              thickness={28}
              groupBelow={0.03}
              maxSegments={8}
              otherLabel="Khác"
              legendAction="select"
            />
          )}
        </>
      )}
    </div>
  );
}
