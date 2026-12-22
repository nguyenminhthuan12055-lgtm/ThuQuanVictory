export const Msg = ({ text }) => (text ? <div className="msg">{text}</div> : null);
export const Err = ({ text }) => (text ? <div className="err">{text}</div> : null);
export const Loading = () => <div className="loading">Đang tải...</div>;
