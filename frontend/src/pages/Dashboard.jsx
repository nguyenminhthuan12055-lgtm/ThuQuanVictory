import { useEffect, useState } from "react";
import { api } from "../api.js";
import { diff, fmtDate, money, shortNum, todayISO } from "../utils.js";
import { Err, Loading } from "../components/Alert.jsx";
import BarChart from "../components/charts/BarChart.jsx";
import SlotTable from "../components/SlotTable.jsx";
import SupplierShare from "../components/SupplierShare.jsx";

function Compare({ cur, c, dataFrom }) {
  const label = c.label.charAt(0).toLowerCase() + c.label.slice(1);
  if (!c.hasData) {
    return (
      <div className="cmp">
        <b>So với {label}:</b>{" "}
        <span className="muted">
          chưa có dữ liệu (dữ liệu bán hàng bắt đầu từ tháng {dataFrom})
        </span>
      </div>
    );
  }
  const r = diff(cur.revenue, c.revenue, "đ"),
    q = diff(cur.qty, c.qty, "quyển");
  return (
    <div className="cmp">
      <div>
        <b>So với {label}:</b> {money(c.revenue)} đ · {money(c.qty)} quyển
      </div>
      <div>
        Doanh thu <span className={"delta " + r.cls}>{r.text}</span>
      </div>
      <div>
        Số lượng <span className={"delta " + q.cls}>{q.text}</span>
      </div>
    </div>
  );
}

export default function Dashboard() {
  const [sum, setSum] = useState(null);
  const [books, setBooks] = useState([]);
  const [day, setDay] = useState(todayISO());
  const [dayData, setDayData] = useState(null);
  const [year, setYear] = useState(new Date().getFullYear());
  const [bookId, setBookId] = useState("");
  const [chart, setChart] = useState(null);
  const [err, setErr] = useState("");
  const [showAlert, setShowAlert] = useState(true);

  useEffect(() => {
    api("/books")
      .then(setBooks)
      .catch(() => {});
  }, []);

  useEffect(() => {
    if (!day) return;
    api("/dashboard?date=" + day)
      .then(setSum)
      .catch((e) => setErr(e.message));
    api("/dashboard/day?date=" + day)
      .then(setDayData)
      .catch((e) => setErr(e.message));
  }, [day]);

  useEffect(() => {
    if (!Number(year) || Number(year) < 2000) return;
    const qs = `year=${year}` + (bookId ? `&bookId=${bookId}` : "");
    const t = setTimeout(
      () =>
        api("/dashboard/monthly?" + qs)
          .then(setChart)
          .catch((e) => setErr(e.message)),
      250,
    );
    return () => clearTimeout(t);
  }, [year, bookId]);

  if (!sum) return err ? <Err text={err} /> : <Loading />;

  const revData = chart
    ? chart.months.map((m) => ({
        key: "m" + m.month,
        label: `Tháng ${m.month}/${chart.year ?? year}`,
        axisLabel: "T" + m.month,
        value: m.revenue,
      }))
    : [];
  const qtyData = chart
    ? chart.months.map((m) => ({
        key: "m" + m.month,
        label: `Tháng ${m.month}/${chart.year ?? year}`,
        axisLabel: "T" + m.month,
        value: m.qty,
      }))
    : [];
  const bookName = bookId
    ? books.find((b) => String(b.id) === String(bookId))?.name || "Sách đã chọn"
    : "Tất cả sách";

  const goLow = () => {
    setShowAlert(false);
    const el = document.getElementById("low-stock");
    if (el) el.scrollIntoView({ behavior: "smooth", block: "start" });
  };

  return (
    <>
      <h1>Tổng quan</h1>
      <Err text={err} />

      {showAlert && sum.lowCount > 0 && (
        <div
          role="alert"
          className="low-alert"
          onClick={goLow}
          title="Bấm để xem danh sách sách sắp hết"
        >
          <button
            type="button"
            aria-label="Tắt thông báo"
            title="Tắt thông báo"
            onClick={(e) => {
              e.stopPropagation();
              setShowAlert(false);
            }}
          >
            ×
          </button>
          <b>Cảnh báo sách sắp hết</b>
          <div>
            Có <b>{sum.lowCount}</b> đầu sách sắp hết hoặc đã hết hàng.
          </div>
          <u>Bấm vào đây để xem danh sách</u>
        </div>
      )}

      <div className="card">
        <div className="rowline">
          <h2 style={{ margin: 0 }}>Doanh thu và số lượng trong ngày</h2>
          <div className="row" style={{ margin: 0 }}>
            <div>
              <label>Chọn ngày</label>
              <input
                type="date"
                value={day}
                onChange={(e) => setDay(e.target.value)}
              />
            </div>
            {day !== todayISO() && (
              <div>
                <button
                  type="button"
                  className="btn"
                  onClick={() => setDay(todayISO())}
                >
                  Về hôm nay
                </button>
              </div>
            )}
          </div>
        </div>
        {dayData && (
          <>
            <div className="cards" style={{ marginBottom: 12 }}>
              <div className="kpi">
                <div className="l">Doanh thu ngày {fmtDate(dayData.date)}</div>
                <div className="v">{money(dayData.revenue)} đ</div>
              </div>
              <div className="kpi blue">
                <div className="l">Số lượng đã bán</div>
                <div className="v">{money(dayData.qty)} quyển</div>
              </div>
              <div className="kpi blue">
                <div className="l">Số hóa đơn</div>
                <div className="v">{dayData.invoices}</div>
              </div>
            </div>
            {dayData.imported && (
              <div className="msg">
                Ngày này gồm số liệu bán cả tháng 09/2026 nhập từ file Excel.
                File chỉ có tổng theo tháng, không có ngày bán chi tiết, nên
                được tính gộp vào ngày 30/09/2026.
              </div>
            )}
            <div style={{ maxHeight: 360, overflowY: "auto" }}>
              <table className="t">
                <thead>
                  <tr>
                    <th>STT</th>
                    <th>Mã</th>
                    <th>Tên sách đã bán</th>
                    <th className="r">SL</th>
                    <th className="r">Doanh thu</th>
                  </tr>
                </thead>
                <tbody>
                  {dayData.products.map((p, i) => (
                    <tr key={p.code}>
                      <td>{i + 1}</td>
                      <td>{p.code}</td>
                      <td>{p.name}</td>
                      <td className="r">{p.qty}</td>
                      <td className="r">{money(p.revenue)}</td>
                    </tr>
                  ))}
                  {dayData.products.length === 0 && (
                    <tr>
                      <td colSpan="5" className="c muted">
                        Không có sách nào được bán trong ngày này
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </>
        )}
      </div>

      <h2>
        Tình trạng hiện tại và so sánh cùng kỳ
        {!sum.isToday && (
          <span
            className="muted"
            style={{ fontSize: 14, fontFamily: "inherit" }}
          >
            {" "}
            (theo ngày {fmtDate(sum.ref)} đã chọn ở trên)
          </span>
        )}
      </h2>
      <div className="cards">
        {sum.periods.map((p) => (
          <div className="kpi" key={p.key}>
            <div className="l">{p.label}</div>
            <div className="v">{money(p.revenue)} đ</div>
            <div style={{ marginBottom: 8 }}>
              <b>{money(p.qty)}</b> quyển đã bán
            </div>
            {p.compares.map((c) => (
              <Compare key={c.label} cur={p} c={c} dataFrom={sum.dataFrom} />
            ))}
            {p.imported && (
              <div className="cmp muted">
                Có gồm số liệu bán tháng 09/2026 nhập từ file Excel.
              </div>
            )}
          </div>
        ))}
      </div>
      <div className="cards">
        <div className="kpi">
          <div className="l">
            Hóa đơn {sum.isToday ? "hôm nay" : "ngày " + fmtDate(sum.ref)}
          </div>
          <div className="v">{sum.invoicesOnDate}</div>
        </div>
        <div className="kpi">
          <div className="l">Đầu sách đang kinh doanh</div>
          <div className="v">{sum.bookCount}</div>
        </div>
        <div className="kpi warn">
          <div className="l">Sách sắp hết / hết hàng</div>
          <div className="v">{sum.lowCount}</div>
        </div>
      </div>

      <div className="card">
        <div className="rowline">
          <h2 style={{ margin: 0 }}>Biểu đồ 12 tháng</h2>
          <div className="row" style={{ margin: 0 }}>
            <div>
              <label>Năm</label>
              <input
                type="number"
                style={{ width: 90 }}
                value={year}
                onChange={(e) => setYear(e.target.value)}
              />
            </div>
            <div>
              <label>Sách</label>
              <select
                style={{ maxWidth: 360 }}
                value={bookId}
                onChange={(e) => setBookId(e.target.value)}
              >
                <option value="">Tất cả sách</option>
                {books.map((b) => (
                  <option key={b.id} value={b.id}>
                    {b.code} - {b.name}
                  </option>
                ))}
              </select>
            </div>
          </div>
        </div>
        {chart && (
          <div className="grid2">
            <div>
              <h2>
                Doanh thu theo tháng{" "}
                <span
                  className="muted"
                  style={{ fontSize: 12, fontWeight: 400 }}
                >
                  (tổng {money(chart.totalRevenue)} đ)
                </span>
              </h2>
              <BarChart
                data={revData}
                label="Doanh thu theo tháng"
                period={`Năm ${chart.year ?? year} · ${bookName}`}
                unit="đ"
                averageLabel="Trung bình mỗi tháng"
                averageShort="TB"
                valueLabel="Doanh thu"
                categoryLabel="Tháng"
                color="var(--series-1)"
                height={200}
                formatValue={money}
                formatTick={shortNum}
              />
            </div>
            <div>
              <h2>
                Số lượng bán theo tháng{" "}
                <span
                  className="muted"
                  style={{ fontSize: 12, fontWeight: 400 }}
                >
                  (tổng {money(chart.totalQty)} quyển)
                </span>
              </h2>
              <BarChart
                data={qtyData}
                label="Số lượng bán theo tháng"
                period={`Năm ${chart.year ?? year} · ${bookName}`}
                unit="quyển"
                averageLabel="Trung bình mỗi tháng"
                averageShort="TB"
                valueLabel="Số lượng"
                categoryLabel="Tháng"
                color="var(--series-2)"
                height={200}
                formatValue={money}
                formatTick={shortNum}
              />
            </div>
          </div>
        )}
      </div>

      <SupplierShare />

      <SlotTable />

      <div className="card" id="low-stock">
        <h2>Cảnh báo sách sắp hết</h2>
        {sum.lowBooks.length === 0 ? (
          <p className="muted">Tất cả sách đều còn đủ tồn kho.</p>
        ) : (
          <table className="t">
            <thead>
              <tr>
                <th>Mã</th>
                <th>Tên sách</th>
                <th className="r">Tồn</th>
              </tr>
            </thead>
            <tbody>
              {sum.lowBooks.map((b) => (
                <tr key={b.code}>
                  <td>{b.code}</td>
                  <td>{b.name}</td>
                  <td className="r">
                    <span className={"tag " + (b.stock === 0 ? "out" : "low")}>
                      {b.stock}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </>
  );
}
