import { useEffect, useRef, useState } from "react";
import { api } from "../api.js";
import { money } from "../utils.js";
import { Err, Loading } from "./Alert.jsx";

const arrow = (sort, key) =>
  sort.key !== key ? "↕" : sort.dir === "asc" ? "▲" : "▼";

const pctOf = (cur, prev) => {
  if (cur == null || prev == null) return null;
  if (prev === 0) return cur === 0 ? 0 : null;
  return Math.round(((cur - prev) / prev) * 100);
};
const PctCell = ({ v }) => {
  if (v == null)
    return (
      <span
        className="muted"
        title="Không tính được phần trăm (thiếu dữ liệu hoặc năm trước bằng 0)"
      >
        —
      </span>
    );
  const cls = v > 0 ? "delta up" : v < 0 ? "delta down" : "muted";
  return (
    <span className={cls}>
      {v > 0 ? "+" : ""}
      {v}%
    </span>
  );
};
const Num = ({ v }) =>
  v == null ? (
    <span className="muted" title="Năm này chưa có hóa đơn nào">
      —
    </span>
  ) : (
    <span className={v === 0 ? "muted" : ""}>{money(v)}</span>
  );

export default function SlotTable() {
  const thisYear = new Date().getFullYear();
  const [years, setYears] = useState([thisYear]);
  const [data, setData] = useState(null);
  const [sort, setSort] = useState({ key: "y" + thisYear, dir: "desc" });
  const [err, setErr] = useState("");

  useEffect(() => {
    api("/dashboard/slots?years=" + years.join(","))
      .then((d) => {
        setData(d);
        setErr("");
      })
      .catch((e) => setErr(e.message));
  }, [years]);

  const [adding, setAdding] = useState(false);
  const [yearInput, setYearInput] = useState("");
  const [yearErr, setYearErr] = useState("");
  const popRef = useRef(null);

  useEffect(() => {
    const close = (e) => {
      if (popRef.current && !popRef.current.contains(e.target))
        setAdding(false);
    };
    document.addEventListener("mousedown", close);
    return () => document.removeEventListener("mousedown", close);
  }, []);

  const setYearsSorted = (arr) =>
    setYears([...new Set(arr)].sort((a, b) => b - a));
  if (!data) return err ? <Err text={err} /> : <Loading />;

  const addYear = (value) => {
    const y = Number(value);
    if (!Number.isInteger(y) || y < 2000 || y > thisYear) {
      setYearErr(`Nhập năm từ 2000 đến ${thisYear}`);
      return;
    }
    if (years.includes(y)) {
      setYearErr(`Năm ${y} đã được chọn`);
      return;
    }
    if (years.length >= 6) {
      setYearErr("Chỉ so sánh tối đa 6 năm");
      return;
    }
    setYearsSorted([...years, y]);
    setYearInput("");
    setYearErr("");
    setAdding(false);
  };

  const base = years[0],
    prevY = years[1],
    compare = years.length > 1;
  const byYear = Object.fromEntries(data.years.map((y) => [y.year, y]));
  const val = (y, key) =>
    byYear[y] && byYear[y].hasData ? (byYear[y].qty[key] ?? 0) : null; // null = chưa có dữ liệu năm đó

  const rows = data.slots.map((s) => {
    const q = {};
    years.forEach((y) => {
      q[y] = val(y, s.key);
    });
    return { ...s, q, pct: compare ? pctOf(q[base], q[prevY]) : null };
  });

  const rank = {};
  [...rows]
    .sort((a, b) => (b.q[base] ?? -1) - (a.q[base] ?? -1))
    .forEach((r, i) => {
      rank[r.key] = i + 1;
    });

  const sortKey =
    sort.key.startsWith("y") && !years.includes(Number(sort.key.slice(1)))
      ? "y" + base
      : sort.key;
  const sorted = [...rows].sort((a, b) => {
    if (sortKey === "name") {
      const c = `${a.days} ${a.name}`.localeCompare(
        `${b.days} ${b.name}`,
        "vi",
        { numeric: true },
      );
      return sort.dir === "asc" ? c : -c;
    }
    const x = sortKey === "pct" ? a.pct : a.q[Number(sortKey.slice(1))];
    const y = sortKey === "pct" ? b.pct : b.q[Number(sortKey.slice(1))];
    if (x == null && y == null) return 0;
    if (x == null) return 1;
    if (y == null) return -1;
    return sort.dir === "asc" ? x - y : y - x;
  });
  const toggle = (key) =>
    setSort((s) =>
      s.key === key
        ? { key, dir: s.dir === "asc" ? "desc" : "asc" }
        : { key, dir: key === "name" ? "asc" : "desc" },
    );
  const Th = ({ k, className, children }) => (
    <th className={"sortable " + (className || "")} onClick={() => toggle(k)}>
      {children}{" "}
      <span className="sortic">
        {arrow({ key: sortKey, dir: sort.dir }, k)}
      </span>
    </th>
  );

  const top = [...rows].sort(
    (a, b) => (b.q[base] ?? -1) - (a.q[base] ?? -1),
  )[0];
  const topQty = top ? (top.q[base] ?? 0) : 0;

  const tot = (y) =>
    byYear[y] && byYear[y].hasData ? byYear[y].total - byYear[y].outside : null;
  const out = (y) =>
    byYear[y] && byYear[y].hasData ? byYear[y].outside : null;

  const earliest = Math.min(thisYear - 4, ...data.dataYears);
  const options = [];
  for (let y = thisYear; y >= earliest; y--)
    if (!years.includes(y)) options.push(y);

  return (
    <div className="card">
      <div className="rowline" style={{ alignItems: "flex-start" }}>
        <div>
          <h2 style={{ marginBottom: 4 }}>Khung giờ bán nhiều sách nhất</h2>
          <p className="muted" style={{ margin: 0, maxWidth: 520 }}>
            Tính theo giờ lập hóa đơn, sắp từ nhiều đến ít. Số liệu bán tháng
            09/2026 nhập từ Excel không có giờ bán nên không nằm trong bảng này.
          </p>
        </div>
        <div style={{ textAlign: "right" }}>
          <div className="yearbar">
            <span className="muted">Chọn năm:</span>
            {years.map((y) => (
              <span key={y} className="ychip">
                {y}
                {years.length > 1 && (
                  <button
                    type="button"
                    aria-label={`Bỏ năm ${y}`}
                    onClick={() => setYearsSorted(years.filter((v) => v !== y))}
                  >
                    ×
                  </button>
                )}
              </span>
            ))}
            <span
              ref={popRef}
              style={{ position: "relative", display: "inline-block" }}
            >
              <button
                type="button"
                className="btn"
                onClick={() => {
                  setAdding(!adding);
                  setYearErr("");
                }}
              >
                + Thêm năm
              </button>
              {adding && (
                <div
                  className="pop"
                  style={{
                    position: "absolute",
                    right: 0,
                    top: "calc(100% + 6px)",
                    zIndex: 30,
                    width: 310,
                    textAlign: "left",
                  }}
                >
                  <form
                    onSubmit={(e) => {
                      e.preventDefault();
                      addYear(yearInput);
                    }}
                  >
                    <label>Nhập năm cần so sánh</label>
                    <div style={{ display: "flex", gap: 6 }}>
                      <input
                        type="number"
                        autoFocus
                        min="2000"
                        max={thisYear}
                        placeholder={`VD: ${thisYear - 1}`}
                        style={{ width: 130 }}
                        value={yearInput}
                        onChange={(e) => {
                          setYearInput(e.target.value);
                          setYearErr("");
                        }}
                      />
                      <button type="submit" className="btn p">
                        Thêm
                      </button>
                    </div>
                  </form>
                  {yearErr && (
                    <div
                      style={{
                        color: "var(--down)",
                        fontSize: 13,
                        marginTop: 6,
                      }}
                    >
                      {yearErr}
                    </div>
                  )}
                  {options.length > 0 && (
                    <>
                      <div
                        className="muted"
                        style={{ margin: "12px 0 6px", fontSize: 13 }}
                      >
                        Hoặc chọn nhanh:
                      </div>
                      <div className="chips" style={{ marginTop: 0 }}>
                        {options.map((y) => (
                          <button
                            type="button"
                            key={y}
                            className="chip"
                            onClick={() => addYear(y)}
                          >
                            {y}
                            {data.dataYears.includes(y)
                              ? ""
                              : " (chưa có dữ liệu)"}
                          </button>
                        ))}
                      </div>
                    </>
                  )}
                </div>
              )}
            </span>
            <button
              type="button"
              className="btn"
              onClick={() =>
                compare
                  ? setYearsSorted([base])
                  : setYearsSorted([base, base - 1])
              }
            >
              {compare ? "Bỏ so sánh" : "So sánh với năm trước"}
            </button>
          </div>
          {compare && (
            <div className="muted" style={{ marginTop: 6, fontSize: 12.5 }}>
              Đã chọn {years.length} năm ({years[years.length - 1]} - {base})
            </div>
          )}
        </div>
      </div>
      <Err text={err} />

      {!byYear[base]?.hasData && (
        <div className="msg">
          Năm {base} chưa có hóa đơn nào nên chưa thống kê được theo khung giờ.
        </div>
      )}
      {topQty === 0 && byYear[base]?.hasData && (
        <div className="msg">
          Năm {base} chưa có hóa đơn nào được lập trong 11 khung giờ này. Các
          hóa đơn hiện có đều lập ngoài khung giờ (xem dòng "Ngoài các khung giờ
          trên").
        </div>
      )}
      {topQty > 0 && (
        <div className="msg">
          Nhiều nhất năm {base}:{" "}
          <b>
            {top.days} - {top.name}
          </b>{" "}
          ({top.time}) với <b>{money(topQty)}</b> quyển.
        </div>
      )}

      <div style={{ overflowX: "auto" }}>
        <table className="t" style={{ maxWidth: compare ? 1100 : 720 }}>
          <thead>
            <tr>
              <th>Hạng</th>
              <Th k="name">Khung giờ</Th>
              <th>Thời gian</th>
              {years.map((y) => (
                <Th key={y} k={"y" + y} className="r">
                  Số quyển {y}
                </Th>
              ))}
              {compare && (
                <Th k="pct" className="r">
                  {base - prevY === 1
                    ? "So với năm trước (%)"
                    : `So với năm ${prevY} (%)`}
                </Th>
              )}
            </tr>
          </thead>
          <tbody>
            {sorted.map((s) => (
              <tr key={s.key}>
                <td>{s.q[base] == null ? "—" : rank[s.key]}</td>
                <td>
                  <b>{s.days}</b> - {s.name}
                </td>
                <td>{s.time}</td>
                {years.map((y) => (
                  <td key={y} className="r">
                    <b>
                      <Num v={s.q[y]} />
                    </b>
                  </td>
                ))}
                {compare && (
                  <td className="r">
                    <PctCell v={s.pct} />
                  </td>
                )}
              </tr>
            ))}
          </tbody>
          <tfoot>
            <tr>
              <td colSpan="3" className="r">
                <b>Tổng 11 khung giờ</b>
              </td>
              {years.map((y) => (
                <td key={y} className="r">
                  <b>
                    <Num v={tot(y)} />
                  </b>
                </td>
              ))}
              {compare && (
                <td className="r">
                  <PctCell v={pctOf(tot(base), tot(prevY))} />
                </td>
              )}
            </tr>
            <tr>
              <td
                colSpan="3"
                className="r muted"
                title="Số quyển bán vào lúc không thuộc ca nào: Thứ 2 đến Thứ 6 trước 17h hoặc sau 20h, Thứ 7 và CN từ 11h đến 13h hoặc sau 20h"
              >
                Ngoài các khung giờ trên
              </td>
              {years.map((y) => (
                <td key={y} className="r muted">
                  <Num v={out(y)} />
                </td>
              ))}
              {compare && <td />}
            </tr>
          </tfoot>
        </table>
      </div>
      {compare && (
        <p className="muted" style={{ marginBottom: 0 }}>
          Dấu "—" nghĩa là năm đó chưa có hóa đơn nào trong hệ thống (không phải
          bằng 0).
        </p>
      )}
    </div>
  );
}
